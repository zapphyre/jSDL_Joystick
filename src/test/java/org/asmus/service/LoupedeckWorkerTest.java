package org.asmus.service;

import org.asmus.builder.EventProducer;
import org.asmus.builder.IntrospectedEventFactory;
import org.asmus.loupedeck.LoupedeckConfig;
import org.asmus.model.AxisReading;
import org.asmus.model.Controller;
import org.asmus.model.DeviceDescription;
import org.asmus.model.EButtonAxisMapping;
import org.asmus.model.ELoupedeckControl;
import org.asmus.model.EQualificationType;
import org.asmus.model.GamepadDevice;
import org.asmus.model.GamepadEvent;
import org.asmus.model.InputValue;
import org.asmus.model.SourceState;
import org.asmus.model.TimedValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoupedeckWorkerTest {

    @Test
    void composesPeerDriversIndependentlyThroughControllerComposer(@TempDir Path tmp) throws Exception {
        Path fakeRawMidi = tmp.resolve("midiC9D0");
        Files.write(fakeRawMidi, new byte[]{
                (byte) 0x90, 0x5F, 0x40, // undo press
                (byte) 0x80, 0x5F, 0x40  // undo release
        });

        LoupedeckConfig config = LoupedeckConfig.builder()
                .devicePath(fakeRawMidi)
                .jitterLock(Duration.ZERO)
                .reconnectInterval(Duration.ofSeconds(10))
                .build();

        StubGamepadDriver stubGamepad = new StubGamepadDriver();
        LoupedeckWorker loupedeck = new LoupedeckWorker(config);

        List<GamepadEvent> qualified = new CopyOnWriteArrayList<>();
        CountDownLatch disconnected = new CountDownLatch(1);
        IntrospectedEventFactory factory = new IntrospectedEventFactory();

        try (ControllerComposer composer = ControllerComposer.of(stubGamepad, loupedeck)) {
            composer.getButtonStream().subscribe(factory.getButtonStream()::processButtonEvents);
            composer.getSourceStateStream()
                    .filter(s -> !s.isConnected())
                    .subscribe(s -> disconnected.countDown());
            factory.getButtonEventStream().subscribe(qualified::add);

            composer.start();
            stubGamepad.pressAndRelease("a");
            assertTrue(disconnected.await(3, TimeUnit.SECONDS), "expected Loupedeck EOF disconnect");
        }

        assertTrue(qualified.stream().anyMatch(e ->
                e.getType() == EButtonAxisMapping.A && e.getQualified() == EQualificationType.RELEASE));
        assertTrue(qualified.stream().anyMatch(e ->
                e.getType() == ELoupedeckControl.UNDO && e.getQualified() == EQualificationType.RELEASE));
    }

    @Test
    void resolvesUnifiedTypeAndModifiersThroughEventProducer(@TempDir Path tmp) throws Exception {
        Path fakeRawMidi = tmp.resolve("midiC9D0");
        Files.write(fakeRawMidi, new byte[]{
                (byte) 0x90, 0x6E, 0x40, // fn press (modifier)
                (byte) 0x90, 0x5F, 0x40, // undo press
                (byte) 0x80, 0x5F, 0x40, // undo release (with fn modifier)
                (byte) 0x80, 0x6E, 0x40, // fn release
                (byte) 0xB0, 0x2E, 0x01  // contrast clockwise (+1)
        });

        LoupedeckConfig config = LoupedeckConfig.builder()
                .devicePath(fakeRawMidi)
                .jitterLock(Duration.ZERO)
                .reconnectInterval(Duration.ofSeconds(10))
                .build();

        List<GamepadEvent> qualified = new CopyOnWriteArrayList<>();
        List<AxisReading> axes = new CopyOnWriteArrayList<>();
        List<SourceState> states = new CopyOnWriteArrayList<>();
        CountDownLatch disconnected = new CountDownLatch(1);

        try (EventProducer producer = new EventProducer()) {
            IntrospectedEventFactory factory = new IntrospectedEventFactory();

            producer.getWorker().getButtonStream().subscribe(factory.getButtonStream()::processButtonEvents);
            producer.getWorker().getRotaryStream().subscribe(factory.getRotaryStream()::processRotaryEvents);
            producer.getWorker().getAxisStream().subscribe(axes::add);
            producer.getWorker().getSourceStateStream().subscribe(states::add);
            producer.getWorker().getSourceStateStream()
                    .filter(s -> !s.isConnected())
                    .subscribe(s -> disconnected.countDown());
            factory.getButtonEventStream().subscribe(qualified::add);

            producer.watchLoupedeck(config);
            assertTrue(disconnected.await(3, TimeUnit.SECONDS), "expected Loupedeck EOF disconnect");
        }

        assertEquals(2, states.size());
        assertTrue(states.get(0).isConnected());
        assertTrue(axes.isEmpty());

        assertTrue(qualified.stream().anyMatch(e ->
                e.getType() == ELoupedeckControl.UNDO
                        && e.getQualified() == EQualificationType.RELEASE
                        && e.getModifiers().equals(Set.of(ELoupedeckControl.FN))));
        assertTrue(qualified.stream().anyMatch(e ->
                e.getType() == ELoupedeckControl.CONTRAST_CW
                        && e.getQualified() == EQualificationType.PUSH));
        assertTrue(qualified.stream()
                .filter(e -> e.getType() == ELoupedeckControl.CONTRAST_CW)
                .allMatch(e -> e.getQualified() == EQualificationType.PUSH));
    }

    @Test
    void describesSelfForLoupedeckJoyWorkerAndComposer() {
        try (LoupedeckWorker loupedeck = new LoupedeckWorker();
             JoyWorker joy = new JoyWorker();
             ControllerComposer composer = ControllerComposer.of(joy, loupedeck)) {

            DeviceDescription ldDesc = loupedeck.describeSelf();
            assertEquals("Loupedeck+", ldDesc.deviceName());
            assertEquals(106, ldDesc.controlCodes().size());
            assertEquals("0x5f", ldDesc.controlCodes().get(ELoupedeckControl.UNDO));
            assertEquals("0x2e:cw", ldDesc.controlCodes().get(ELoupedeckControl.CONTRAST_CW));

            DeviceDescription joyDefault = joy.describeSelf();
            assertEquals("Linux Gamepad", joyDefault.deviceName());
            assertEquals("leftshoulder", joyDefault.controlCodes().get(EButtonAxisMapping.BUMPER_LEFT));

            DeviceDescription joySdl = JoyWorker.describeController(new Controller(
                    6, 11, "/dev/input/js0",
                    "0300,Xbox,a:b0,b:b1,leftshoulder:b4,leftx:a0,dpup:h0.1,dpdown:h0.4,dpleft:h0.8,dpright:h0.2,",
                    "Xbox"));
            assertEquals("b0", joySdl.controlCodes().get(EButtonAxisMapping.A));
            assertEquals("b4", joySdl.controlCodes().get(EButtonAxisMapping.BUMPER_LEFT));
            assertEquals("a0", joySdl.controlCodes().get(EButtonAxisMapping.LEFT_STICK_X));

            assertEquals(2, composer.describeSelf().size());
            assertEquals("0x5f", composer.describeAllControls().get(ELoupedeckControl.UNDO));
            assertEquals("leftshoulder", composer.describeAllControls().get(EButtonAxisMapping.BUMPER_LEFT));
        }
    }

    static class StubGamepadDriver implements DeviceDriver {

        private final Sinks.Many<List<TimedValue>> buttons = Sinks.many().multicast().directBestEffort();
        private final Sinks.Many<AxisReading> axes = Sinks.many().multicast().directBestEffort();
        private final Sinks.Many<SourceState> states = Sinks.many().multicast().directBestEffort();
        private final GamepadDevice dev = new GamepadDevice("StubGamepad", "/dev/input/js99");

        void pressAndRelease(String name) {
            buttons.tryEmitNext(List.of(new TimedValue(new InputValue<>(true, name, dev))));
            buttons.tryEmitNext(List.of(new TimedValue(new InputValue<>(false, name, dev))));
        }

        @Override
        public Runnable start() {
            return this::close;
        }

        @Override
        public DeviceDescription describeSelf() {
            return new DeviceDescription(dev.name(), dev.dev(), Map.of(EButtonAxisMapping.A, "b0"));
        }

        @Override
        public Flux<List<TimedValue>> getButtonStream() {
            return buttons.asFlux();
        }

        @Override
        public Flux<AxisReading> getAxisStream() {
            return axes.asFlux();
        }

        @Override
        public Flux<SourceState> getSourceStateStream() {
            return states.asFlux();
        }

        @Override
        public void close() {
            buttons.tryEmitComplete();
            axes.tryEmitComplete();
            states.tryEmitComplete();
        }
    }
}
