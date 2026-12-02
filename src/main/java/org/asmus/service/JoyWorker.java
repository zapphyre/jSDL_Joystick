package org.asmus.service;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.asmus.SDLJoystick;
import org.asmus.model.*;
import org.bbi.linuxjoy.LinuxJoystick;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static fs.watcher.FsWatcher.watch;
import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_DELETE;
import static java.util.Optional.of;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.toMap;
import static org.asmus.tool.SdlStringMapper.translate;

/**
 * {@link DeviceDriver} for Linux {@code /dev/input/js*} joysticks/gamepads with {@code fs-watcher}
 * hot-plug detection and SDL controller mapping lookup.
 */
@Slf4j
public class JoyWorker implements DeviceDriver {

    private static final Predicate<Controller> PATH_EXISTS = q -> Files.exists(Path.of(q.device()));
    private static final Predicate<ButtonNamePosition> IS_AXIS = ButtonNamePosition::isAxis;
    private static final Predicate<ButtonNamePosition> IS_HAT = ButtonNamePosition::isHat;
    private static final Predicate<ButtonNamePosition> AXIS_OR_HAT = IS_AXIS.or(IS_HAT);

    private final List<Integer> deviceIds;
    private final Sinks.Many<List<TimedValue>> buttonStream = Sinks.many().multicast().directBestEffort();
    private final Sinks.Many<AxisReading> axisStream = Sinks.many().multicast().directBestEffort();
    private final Sinks.Many<SourceState> sourceStateStream = Sinks.many().multicast().directBestEffort();
    private final List<Runnable> teardowns = new CopyOnWriteArrayList<>();
    private final AtomicReference<Controller> activeController = new AtomicReference<>();

    public JoyWorker(Integer... deviceIds) {
        this.deviceIds = List.of(deviceIds);
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    @Override
    public Runnable start() {
        watchDeviceIds(deviceIds.toArray(Integer[]::new));
        return this::close;
    }

    public List<Runnable> watchDeviceIds(Integer... ids) {
        List<Runnable> started = Arrays.stream(ids)
                .map("/dev/input/js%01d"::formatted)
                .peek(watchFsEvents(ENTRY_CREATE, ENTRY_DELETE))
                .map(JoyWorker::getControllerMappings)
                .filter(Objects::nonNull)
                .filter(PATH_EXISTS)
                .map(q -> watchingDevice(q.device()).apply(q))
                .toList();
        teardowns.addAll(started);
        return started;
    }

    @SneakyThrows
    public Function<Controller, Runnable> watchingDevice(String devicePath) {
        return controller -> {
            LinuxJoystick j = new LinuxJoystick(controller.device(), controller.buttons(), controller.axes());
            SourceState.SourceStateBuilder stateBuilder = SourceState.builder().devicePath(devicePath);

            List<ButtonNamePosition> mappings = translate(controller.mapping());
            List<ButtonNamePosition> axisMappings = mappings.stream().filter(AXIS_OR_HAT).toList();
            List<ButtonNamePosition> buttonMappings = mappings.stream().filter(not(AXIS_OR_HAT)).toList();

            ControllerDevice device = new ControllerDevice(
                    axisMappings, buttonMappings, new GamepadDevice(controller.name(), controller.device()), j);

            activeController.set(controller);
            Runnable stopPoller = startPoller(device, stateBuilder);
            sourceStateStream.tryEmitNext(stateBuilder.connected(true).build());

            Runnable teardown = () -> {
                activeController.compareAndSet(controller, null);
                j.close();
                stopPoller.run();
                sourceStateStream.tryEmitNext(stateBuilder.connected(false).build());
            };
            teardowns.add(teardown);
            return teardown;
        };
    }

    @SneakyThrows
    private Runnable startPoller(ControllerDevice dev, SourceState.SourceStateBuilder stateBuilder) {
        Thread.sleep(100);

        LinuxJoystick j = dev.joystick();
        j.open();

        JoyStateMapper jMapper = new JoyStateMapper(j);
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        ScheduledFuture<?> future = executor.schedule(() -> pollLoop(dev, j, jMapper, stateBuilder), 0, TimeUnit.MILLISECONDS);

        return () -> {
            future.cancel(true);
            executor.shutdownNow();
        };
    }

    private void pollLoop(
            ControllerDevice dev,
            LinuxJoystick j,
            JoyStateMapper jMapper,
            SourceState.SourceStateBuilder stateBuilder) {
        while (j.isDeviceOpen() && !Thread.currentThread().isInterrupted()) {
            j.poll();
            Optional.of(j)
                    .filter(LinuxJoystick::isChanged)
                    .ifPresent(changed -> emitSnapshot(dev, jMapper, stateBuilder));
        }
    }

    private void emitSnapshot(
            ControllerDevice dev,
            JoyStateMapper jMapper,
            SourceState.SourceStateBuilder stateBuilder) {
        Map<String, Integer> axisVals = dev.axisMappings().stream()
                .map(jMapper.toIV(LinuxJoystick::getAxisState, dev.device()))
                .collect(toMap(InputValue::name, InputValue::value));

        axisStream.tryEmitNext(new AxisReading(axisVals, dev.device()));

        List<TimedValue> buttonVals = dev.buttonMappings().stream()
                .map(jMapper.toIV(LinuxJoystick::getButtonState, dev.device()))
                .map(TimedValue::new)
                .toList();

        sourceStateStream.tryEmitNext(stateBuilder.connected(true).build());
        buttonStream.tryEmitNext(buttonVals);
    }

    private Consumer<String> watchFsEvents(WatchEvent.Kind<?>... events) {
        return watchedPath -> {
            AtomicReference<Runnable> teardown = new AtomicReference<>(() -> {
            });

            try {
                watch(Path.of(watchedPath))
                        .forEvents(events)
                        .onChange(c -> handleFsEvent(watchedPath, c.kind(), c.path(), teardown));
            } catch (IOException e) {
                ofNullable(teardown.get()).ifPresent(Runnable::run);
            }
        };
    }

    private void handleFsEvent(
            String watchedPath,
            WatchEvent.Kind<?> kind,
            Path eventPath,
            AtomicReference<Runnable> teardown) {
        of(kind)
                .filter(ENTRY_CREATE::equals)
                .map(k -> eventPath.toString())
                .map(JoyWorker::getControllerMappings)
                .map(watchingDevice(watchedPath))
                .ifPresentOrElse(teardown::set, () -> teardown.get().run());
    }

    @SneakyThrows
    public static Controller getControllerMappings(String path) {
        log.info("trying to get mapping for {}", path);
        int index = Integer.parseInt(path.substring(path.length() - 1));
        SDLJoystick sdl = null;

        try {
            sdl = new SDLJoystick(index);
            return Optional.of(sdl)
                    .filter(SDLJoystick::open)
                    .map(opened -> new Controller(
                            opened.getJoystickNumAxes() + opened.getJoystickNumHats() * 2,
                            opened.getJoystickNumButtons(),
                            path,
                            opened.getControllerMapping(),
                            opened.getJoystickName()))
                    .map(c -> {
                        log.info("recognized controller name: {}", c.name());
                        log.debug("controller mapping: {}", c.mapping());
                        return c;
                    })
                    .orElse(null);
        } catch (Exception e) {
            log.warn("error while initializing SDL joystick: {}", e.getMessage());
            return null;
        } finally {
            ofNullable(sdl).ifPresent(SDLJoystick::close);
        }
    }

    @Override
    public DeviceDescription describeSelf() {
        return ofNullable(activeController.get())
                .map(JoyWorker::describeController)
                .orElseGet(() -> new DeviceDescription("Linux Gamepad", null, defaultControlCodes()));
    }

    static DeviceDescription describeController(Controller controller) {
        Map<InputControl, String> codes = translate(controller.mapping()).stream()
                .collect(toMap(
                        b -> InputControl.resolve(b.getButtonName()),
                        ButtonNamePosition::getButtonCode,
                        (a, b) -> a,
                        LinkedHashMap::new));
        return new DeviceDescription(controller.name(), controller.device(), Collections.unmodifiableMap(codes));
    }

    static Map<InputControl, String> defaultControlCodes() {
        return Arrays.stream(EButtonAxisMapping.values())
                .filter(c -> c != EButtonAxisMapping.OTHER)
                .collect(toMap(
                        Function.identity(),
                        EButtonAxisMapping::getMapping,
                        (a, b) -> a,
                        LinkedHashMap::new));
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
    public Flux<SourceState> getSourceStateStream() {
        return sourceStateStream.asFlux();
    }

    @Override
    public void close() {
        List.copyOf(teardowns).forEach(Runnable::run);
        teardowns.clear();
        axisStream.tryEmitComplete();
        buttonStream.tryEmitComplete();
        sourceStateStream.tryEmitComplete();
    }

    record JoyStateMapper(LinuxJoystick joystick) {
        <T> Function<ButtonNamePosition, InputValue<T>> toIV(BiFunction<LinuxJoystick, Integer, T> getter, GamepadDevice device) {
            return q -> new InputValue<>(getter.apply(joystick, q.getPosition()), q.getButtonName(), device);
        }
    }
}
