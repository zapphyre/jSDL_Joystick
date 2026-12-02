package org.asmus.builder;

import lombok.Getter;
import org.asmus.loupedeck.LoupedeckConfig;
import org.asmus.model.AxisReading;
import org.asmus.model.Controller;
import org.asmus.model.DeviceDescription;
import org.asmus.model.SourceState;
import org.asmus.model.TimedValue;
import org.asmus.service.ControllerComposer;
import org.asmus.service.DeviceDriver;
import org.asmus.service.InputWorker;
import org.asmus.service.JoyWorker;
import org.asmus.service.LoupedeckWorker;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Convenience facade wiring independent {@link DeviceDriver}s ({@link JoyWorker}, {@link LoupedeckWorker}, ...)
 * into a {@link ControllerComposer}. Contains no hardware-specific logic itself.
 */
public class EventProducer implements InputWorker, AutoCloseable {

    @Getter
    private final ControllerComposer composer = new ControllerComposer();
    private final LoupedeckConfig defaultLoupedeckConfig;

    public EventProducer() {
        this(LoupedeckConfig.defaults());
    }

    public EventProducer(LoupedeckConfig loupedeckConfig) {
        this.defaultLoupedeckConfig = Objects.requireNonNull(loupedeckConfig);
    }

    /** Returns the composed {@link InputWorker} output surface (all registered drivers merged). */
    public InputWorker getWorker() {
        return composer;
    }

    /** Starts both Linux joystick watching ({@code /dev/input/js<id>}) and Loupedeck+ watching. */
    public List<Runnable> watchForDevices(Integer... ids) {
        return List.of(watchJoysticks(ids), watchLoupedeck());
    }

    /** Registers and starts a standalone {@link JoyWorker} for the given {@code /dev/input/js<id>} indices. */
    public Runnable watchJoysticks(Integer... ids) {
        return watchDriver(new JoyWorker(ids));
    }

    /** Registers and starts a standalone {@link LoupedeckWorker} using the default {@link LoupedeckConfig}. */
    public Runnable watchLoupedeck() {
        return watchLoupedeck(defaultLoupedeckConfig);
    }

    /** Registers and starts a standalone {@link LoupedeckWorker} with a custom {@link LoupedeckConfig}. */
    public Runnable watchLoupedeck(LoupedeckConfig config) {
        return watchDriver(new LoupedeckWorker(config));
    }

    /** Registers and starts any custom {@link DeviceDriver}. */
    public Runnable watchDriver(DeviceDriver driver) {
        return composer.registerAndStart(driver);
    }

    public Optional<LoupedeckWorker> getLoupedeckWorker() {
        return composer.findDriver(LoupedeckWorker.class);
    }

    public Optional<JoyWorker> getJoyWorker() {
        return composer.findDriver(JoyWorker.class);
    }

    public List<DeviceDescription> describeDevices() {
        return composer.describeSelf();
    }

    @Override
    public Flux<List<TimedValue>> getButtonStream() {
        return composer.getButtonStream();
    }

    @Override
    public Flux<AxisReading> getAxisStream() {
        return composer.getAxisStream();
    }

    @Override
    public Flux<SourceState> getSourceStateStream() {
        return composer.getSourceStateStream();
    }

    @Override
    public void close() {
        composer.close();
    }

    public static Controller getControllerMappings(String path) {
        return JoyWorker.getControllerMappings(path);
    }
}
