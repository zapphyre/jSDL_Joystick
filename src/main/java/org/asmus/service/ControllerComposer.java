package org.asmus.service;

import org.asmus.model.AxisReading;
import org.asmus.model.DeviceDescription;
import org.asmus.model.InputControl;
import org.asmus.model.RotaryStep;
import org.asmus.model.SourceState;
import org.asmus.model.TimedValue;
import reactor.core.Disposable;
import reactor.core.Disposables;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Hardware-agnostic stream composer. Aggregates any number of independent {@link DeviceDriver}s /
 * {@link InputWorker}s (e.g. {@link JoyWorker} and {@link LoupedeckWorker}) into a single unified
 * {@link InputWorker} output surface for downstream observers.
 */
public class ControllerComposer implements InputWorker, AutoCloseable {

    private final Sinks.Many<List<TimedValue>> buttonStream = Sinks.many().multicast().directBestEffort();
    private final Sinks.Many<AxisReading> axisStream = Sinks.many().multicast().directBestEffort();
    private final Sinks.Many<RotaryStep> rotaryStream = Sinks.many().multicast().directBestEffort();
    private final Sinks.Many<SourceState> sourceStateStream = Sinks.many().multicast().directBestEffort();

    private final Object emitLock = new Object();

    private final List<DeviceDriver> drivers = new CopyOnWriteArrayList<>();
    private final Map<DeviceDriver, Runnable> activeDrivers = new ConcurrentHashMap<>();
    private final List<Runnable> activeBridges = new CopyOnWriteArrayList<>();
    private final AtomicBoolean started = new AtomicBoolean(false);

    public static ControllerComposer of(DeviceDriver... drivers) {
        ControllerComposer composer = new ControllerComposer();
        Arrays.stream(drivers).forEach(composer::register);
        return composer;
    }

    /**
     * Registers a {@link DeviceDriver}. If the composer is already started, the driver is bridged
     * and started immediately; otherwise it starts when {@link #start()} is invoked.
     */
    public ControllerComposer register(DeviceDriver driver) {
        Objects.requireNonNull(driver);
        drivers.add(driver);
        Optional.of(driver)
                .filter(d -> started.get())
                .ifPresent(this::activate);
        return this;
    }

    /**
     * Registers and immediately starts a {@link DeviceDriver}, returning a teardown handle for just
     * that driver (safe to combine with {@link #start()} — never double-starts).
     */
    public Runnable registerAndStart(DeviceDriver driver) {
        Objects.requireNonNull(driver);
        drivers.add(driver);
        return activate(driver);
    }

    /**
     * Bridges an externally managed {@link InputWorker} into this composer's streams without taking
     * ownership of its lifecycle.
     */
    public Runnable attach(InputWorker source) {
        Objects.requireNonNull(source);
        Disposable bridge = Disposables.composite(
                source.getButtonStream().subscribe(this::emitButtons),
                source.getAxisStream().subscribe(this::emitAxis),
                source.getRotaryStream().subscribe(this::emitRotary),
                source.getSourceStateStream().subscribe(this::emitSourceState)
        );
        Runnable teardown = bridge::dispose;
        activeBridges.add(teardown);
        return () -> {
            teardown.run();
            activeBridges.remove(teardown);
        };
    }

    private void emitButtons(List<TimedValue> values) {
        synchronized (emitLock) {
            buttonStream.tryEmitNext(values);
        }
    }

    private void emitAxis(AxisReading reading) {
        synchronized (emitLock) {
            axisStream.tryEmitNext(reading);
        }
    }

    private void emitRotary(RotaryStep step) {
        synchronized (emitLock) {
            rotaryStream.tryEmitNext(step);
        }
    }

    private void emitSourceState(SourceState state) {
        synchronized (emitLock) {
            sourceStateStream.tryEmitNext(state);
        }
    }

    /** Starts all registered drivers (idempotent) and returns a teardown handle that closes everything. */
    public Runnable start() {
        Optional.of(started.compareAndSet(false, true))
                .filter(Boolean::booleanValue)
                .ifPresent(ok -> drivers.forEach(this::activate));
        return this::close;
    }

    public List<DeviceDriver> getDrivers() {
        return List.copyOf(drivers);
    }

    public <T extends DeviceDriver> Optional<T> findDriver(Class<T> type) {
        return drivers.stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst();
    }

    public List<DeviceDescription> describeSelf() {
        return drivers.stream()
                .map(DeviceDriver::describeSelf)
                .toList();
    }

    public Map<InputControl, String> describeAllControls() {
        return Collections.unmodifiableMap(drivers.stream()
                .map(DeviceDriver::describeSelf)
                .flatMap(d -> d.controlCodes().entrySet().stream())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new)));
    }

    @Override
    public Flux<List<TimedValue>> getButtonStream() {
        return buttonStream.asFlux();
    }

    @Override
    public Flux<AxisReading> getAxisStream() {
        return axisStream.asFlux();
    }

    @Override
    public Flux<RotaryStep> getRotaryStream() {
        return rotaryStream.asFlux();
    }

    @Override
    public Flux<SourceState> getSourceStateStream() {
        return sourceStateStream.asFlux();
    }

    @Override
    public void close() {
        started.set(false);
        List.copyOf(activeDrivers.values()).forEach(Runnable::run);
        activeDrivers.clear();
        List.copyOf(activeBridges).forEach(Runnable::run);
        activeBridges.clear();
        drivers.clear();
        buttonStream.tryEmitComplete();
        axisStream.tryEmitComplete();
        rotaryStream.tryEmitComplete();
        sourceStateStream.tryEmitComplete();
    }

    private Runnable activate(DeviceDriver driver) {
        return activeDrivers.computeIfAbsent(driver, d -> {
            Runnable detach = attach(d);
            Runnable stopDriver = d.start();
            return () -> {
                detach.run();
                stopDriver.run();
                activeDrivers.remove(d);
                drivers.remove(d);
            };
        });
    }
}
