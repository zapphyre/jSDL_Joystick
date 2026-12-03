package org.asmus.service;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.asmus.loupedeck.LoupedeckConfig;
import org.asmus.loupedeck.LoupedeckFlux;
import org.asmus.loupedeck.compat.AxisAccumulator;
import org.asmus.loupedeck.device.DeviceDescriptor;
import org.asmus.loupedeck.event.ButtonEvent;
import org.asmus.loupedeck.event.ConnectionEvent;
import org.asmus.loupedeck.event.RotateEvent;
import org.asmus.model.AxisReading;
import org.asmus.model.DeviceDescription;
import org.asmus.model.GamepadDevice;
import org.asmus.model.InputControl;
import org.asmus.model.InputValue;
import org.asmus.model.RotaryStep;
import org.asmus.model.SourceState;
import org.asmus.model.TimedValue;
import reactor.core.publisher.Flux;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@link DeviceDriver} backed by {@link LoupedeckFlux}. Emits physical button presses/releases,
 * virtual {@code <knob>_cw} / {@code <knob>_ccw} pulses on encoder rotation, accumulated virtual
 * axes in {@code [-32767, +32767]}, and hot-plug {@link SourceState} events.
 */
@Slf4j
public class LoupedeckWorker implements DeviceDriver {

    public static final String DEVICE_NAME = "Loupedeck+";

    @Getter
    private final LoupedeckFlux flux;
    private final boolean includeRotationPulses;
    private final int axisStep;
    private final boolean resetAxisOnKnobPress;

    public LoupedeckWorker() {
        this(LoupedeckConfig.defaults());
    }

    public LoupedeckWorker(LoupedeckConfig config) {
        this(config, true, AxisAccumulator.DEFAULT_STEP, false);
    }

    public LoupedeckWorker(
            LoupedeckConfig config,
            boolean includeRotationPulses,
            int axisStep,
            boolean resetAxisOnKnobPress) {
        this.flux = LoupedeckFlux.create(config);
        this.includeRotationPulses = includeRotationPulses;
        this.axisStep = axisStep;
        this.resetAxisOnKnobPress = resetAxisOnKnobPress;
    }

    @Override
    public Runnable start() {
        flux.start();
        return this::close;
    }

    @Override
    public DeviceDescription describeSelf() {
        DeviceDescriptor raw = flux.describeSelf(includeRotationPulses);
        Map<InputControl, String> mapped = raw.controlCodes().entrySet().stream()
                .collect(Collectors.toMap(
                        e -> InputControl.resolve(e.getKey()),
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new));
        return new DeviceDescription(raw.name(), raw.devicePath(), Collections.unmodifiableMap(mapped));
    }

    @Override
    public Flux<List<TimedValue>> getButtonStream() {
        return flux.buttons()
                .map(this::toTimedValues);
    }

    @Override
    public Flux<AxisReading> getAxisStream() {
        return Flux.empty();
    }

    @Override
    public Flux<RotaryStep> getRotaryStream() {
        return flux.rotations()
                .map(this::toRotaryStep);
    }

    @Override
    public Flux<SourceState> getSourceStateStream() {
        return flux.connections()
                .map(LoupedeckWorker::toSourceState);
    }

    @Override
    public void close() {
        flux.close();
    }

    private List<TimedValue> toTimedValues(ButtonEvent event) {
        return List.of(new TimedValue(new InputValue<>(event.pressed(), event.name(), currentDevice())));
    }

    private RotaryStep toRotaryStep(RotateEvent event) {
        return new RotaryStep(event.name(), event.delta(), currentDevice());
    }

    private GamepadDevice currentDevice() {
        String path = flux.device().connectedDevice().map(Path::toString).orElse("loupedeck+");
        return new GamepadDevice(DEVICE_NAME, path);
    }

    private static SourceState toSourceState(ConnectionEvent event) {
        return SourceState.builder()
                .connected(event.connected())
                .devicePath(event.devicePath())
                .build();
    }
}
