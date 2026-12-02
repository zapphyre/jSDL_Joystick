package org.asmus.builder;

import org.asmus.behaviour.ActuationBehaviour;
import org.asmus.builder.closure.button.OsDevice;
import org.asmus.builder.closure.button.RawArrowSource;
import org.asmus.digitizer.AxisDigitizer;
import org.asmus.digitizer.EdgeTriggerDigitizer;
import org.asmus.digitizer.StepRangeDigitizer;
import org.asmus.introspect.impl.BothIntrospector;
import org.asmus.introspect.impl.PushIntrospector;
import org.asmus.introspect.impl.ReleaseIntrospector;
import org.asmus.mapper.GamepadStateMapper;
import org.asmus.model.*;
import org.asmus.qualifier.impl.AutoLongClickQualifier;
import org.asmus.qualifier.impl.ImmediateQualifier;
import org.asmus.qualifier.impl.ModifierAndLongPressQualifier;
import org.asmus.qualifier.impl.MultiplicityQualifier;
import org.asmus.tool.AxisMapper;
import org.asmus.tool.EventMapper;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.asmus.model.NamingConstants.MAX;
import static reactor.core.publisher.Flux.fromStream;

public class IntrospectedEventFactory {
    private final Sinks.Many<GamepadEvent> qualifiedEventStream = Sinks.many().multicast().directBestEffort();

    private final ScheduledExecutorService executorService = Executors.newScheduledThreadPool(10);

    static Predicate<Map.Entry<String, Integer>> notZeroFor(String axisName) {
        return q -> q.getKey().equals(axisName) && q.getValue() != 0;
    }

    private final ActuationBehaviour MODIFIER = ActuationBehaviour.builder()
            .introspector(new ReleaseIntrospector())
            .qualifier(new ModifierAndLongPressQualifier())
            .build();

    private final ActuationBehaviour LONG = ActuationBehaviour.builder()
            .introspector(new BothIntrospector())
            .qualifier(new AutoLongClickQualifier(executorService))
            .build();

    private final ActuationBehaviour PUSH = ActuationBehaviour.builder()
            .introspector(new PushIntrospector())
            .qualifier(new ImmediateQualifier())
            .build();

    private final ActuationBehaviour MULTIPLICITY = ActuationBehaviour.builder()
            .introspector(new BothIntrospector())
            .qualifier(new MultiplicityQualifier(executorService))
            .build();

    List<ActuationBehaviour> behaviours = List.of(MODIFIER, LONG, PUSH, MULTIPLICITY);

    Predicate<Map.Entry<String, Integer>> onlyDpValues = q -> q.getKey().contains("dp");

    Consumer<ButtonClick> qualify = c -> behaviours.forEach(q -> Optional.ofNullable(c)
            .map(q.getIntrospector()::translate)
            .ifPresent(q.getQualifier().useStream(qualifiedEventStream)::qualify));

    public OsDevice getButtonStream() {
        GamepadStateMapper gamepadStateMapper = new GamepadStateMapper();
        return states -> states.stream()
                .map(gamepadStateMapper::map)
                .filter(Objects::nonNull)
                .forEach(qualify);
    }

    public RawArrowSource getArrowsStream() {
        return axisStates -> {
            Stream<GamepadEvent> vertical = axisStates.values().entrySet().stream()
                    .filter(onlyDpValues)
                    .filter(notZeroFor(EButtonAxisMapping.UP.getMapping()))
                    .map(AxisMapper.mapVertical);

            Stream<GamepadEvent> horizontal = axisStates.values().entrySet().stream()
                    .filter(onlyDpValues)
                    .filter(notZeroFor(EButtonAxisMapping.LEFT.getMapping()))
                    .map(AxisMapper.mapHorizontal);

            Disposable subscribe = Flux.merge(fromStream(vertical), fromStream(horizontal))
                    .map(q -> {
                        Set<String> modNames = MODIFIER.getIntrospector().getModifiersResetEvents();
                        return q.withModifiers(modNames.stream()
                                        .map(EButtonAxisMapping::getByMappingName)
                                        .collect(Collectors.toSet()))
                                .withModifierControls(modNames.stream()
                                        .map(InputControl::resolve)
                                        .collect(Collectors.toSet()));
                    })
                    .map(q -> q.withDevice(axisStates.device()))
                    .subscribe(qualifiedEventStream::tryEmitNext);

            subscribe.dispose();
        };
    }

    static Predicate<GamepadEvent> edgeValue = q -> Math.abs(q.getPosition()) == MAX;

    public RawArrowSource rightTriggerDigitizedProcessor() {
        return genericDigitizedTriggerProcessor(EButtonAxisMapping.TRIGGER_RIGHT);
    }

    public RawArrowSource leftTriggerDigitizedProcessor() {
        return genericDigitizedTriggerProcessor(EButtonAxisMapping.TRIGGER_LEFT);
    }

    public RawArrowSource rightTriggerContinuousProcessor() {
        return genericContinuousTriggerProcessor(EButtonAxisMapping.TRIGGER_RIGHT);
    }

    public RawArrowSource leftTriggerContinuousProcessor() {
        return genericContinuousTriggerProcessor(EButtonAxisMapping.TRIGGER_LEFT);
    }

    public RawArrowSource leftStickStream() {
        return genericDigitizedStickAxisProcessor(EButtonAxisMapping.LEFT_STICK_X, EButtonAxisMapping.LEFT_STICK_Y);
    }

    public RawArrowSource rightStickStream() {
        return genericDigitizedStickAxisProcessor(EButtonAxisMapping.RIGHT_STICK_X, EButtonAxisMapping.RIGHT_STICK_Y);
    }

    RawArrowSource genericDigitizedStickAxisProcessor(EButtonAxisMapping x, EButtonAxisMapping y) {
        AxisDigitizer digitizer = new AxisDigitizer(qualifiedEventStream);
        Map<EButtonAxisMapping, Integer> mem = new HashMap<>();
        return r -> {
            Map<String, Integer> q = r.values();
            Integer xVal = q.get(x.getMapping());
            Integer yVal = q.get(y.getMapping());

            if (still(x, mem).test(xVal) && still(y, mem).test(yVal))
                return;

            Optional.of(new AxisReading(Map.of(x.getMapping(), xVal, y.getMapping(), yVal), r.device()))
                    .map(EventMapper.translateAxis(x.getMapping(), y.getMapping()))
                    .ifPresent(digitizer.digitize(x, 7));
        };
    }

    Predicate<Integer> still(EButtonAxisMapping ax, Map<EButtonAxisMapping, Integer> mem) {
        return q -> {
            Integer prev = mem.put(ax, q);

            if (prev == null) return false;

            return prev.equals(q);
        };
    }

    public RawArrowSource leftDigitizedRangeTriggerStream() {
        return genericDigitizedTriggerStepProcessor(EButtonAxisMapping.TRIGGER_LEFT);
    }

    public RawArrowSource rightDigitizedRangeTriggerStream() {
        return genericDigitizedTriggerStepProcessor(EButtonAxisMapping.TRIGGER_RIGHT);
    }

    Function<AxisReading, Stream<GamepadEvent>> continuousTriggerProcessor(EButtonAxisMapping axis,
                                                                           Map<EButtonAxisMapping, Integer> mem) {
        return q -> q.values().entrySet().stream()
                .filter(actionFor(axis, mem))
                .map(p -> GamepadEvent.builder()
                        .qualified(EQualificationType.MULTIPLE) // maybe too early set / too high of a qualif.
                        .position(p.getValue())
                        .control(axis)
                        .type(axis)
                        .build())
                .map(p -> {
                    Set<String> modNames = MODIFIER.getIntrospector().getModifiersResetEvents();
                    return p.withModifiers(modNames.stream()
                                    .map(EButtonAxisMapping::getByMappingName)
                                    .collect(Collectors.toSet()))
                            .withModifierControls(modNames.stream()
                                    .map(InputControl::resolve)
                                    .collect(Collectors.toSet()));
                })
                .map(e -> e.withDevice(q.device()))
                ;
    }

    RawArrowSource genericDigitizedTriggerStepProcessor(EButtonAxisMapping axisMapping) {
        StepRangeDigitizer digitizer = new StepRangeDigitizer(qualifiedEventStream);
        Map<EButtonAxisMapping, Integer> mem = new HashMap<>(); // has to be created here, in the instance closure

        return q -> continuousTriggerProcessor(axisMapping, mem).apply(q)
                .forEach(digitizer.digitize(7));
    }

    RawArrowSource genericContinuousTriggerProcessor(EButtonAxisMapping axisMapping) {
        Map<EButtonAxisMapping, Integer> mem = new HashMap<>(); // has to be created here, in the instance closure
        AtomicInteger prev = new AtomicInteger(0);

        return q -> continuousTriggerProcessor(axisMapping, mem).apply(q)
                .map(g -> g.withPosition(g.getPosition() + MAX))
                .map(g -> g.withLogicalEventType(
                        g.getPosition() > prev.getAndSet(g.getPosition()) ?
                                ELogicalEventType.STEP_POSITIVE : ELogicalEventType.STEP_NEGATIVE
                ))
                .forEach(qualifiedEventStream::tryEmitNext);
    }

    RawArrowSource genericDigitizedTriggerProcessor(EButtonAxisMapping axisMapping) {
        EdgeTriggerDigitizer digitizer = new EdgeTriggerDigitizer(qualifiedEventStream);
        Map<EButtonAxisMapping, Integer> mem = new HashMap<>();

        return q -> continuousTriggerProcessor(axisMapping, mem).apply(q)
                .filter(edgeValue)
                .forEach(digitizer.digitize());
    }

    static Predicate<Map.Entry<String, Integer>> actionFor(EButtonAxisMapping name, Map<EButtonAxisMapping, Integer> mem) {
        return AxisMapper.valueFor(name.getMapping()).and(p -> {
            Integer prev = mem.put(name, p.getValue());

            if (prev == null) return false;

            int pos = p.getValue();

            return prev != pos;
        });
    }

    public Flux<GamepadEvent> getButtonEventStream() {
        return qualifiedEventStream.asFlux();
    }
}
