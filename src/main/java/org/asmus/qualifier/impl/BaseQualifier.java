package org.asmus.qualifier.impl;

import lombok.RequiredArgsConstructor;
import org.asmus.model.ButtonClick;
import org.asmus.model.GamepadEvent;
import org.asmus.model.InputControl;
import org.asmus.qualifier.Qualifier;
import org.asmus.qualifier.QualifyBuilder;
import reactor.core.publisher.Sinks;

import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public abstract class BaseQualifier implements QualifyBuilder, Qualifier {

    final long longStep = 420;

    Sinks.Many<GamepadEvent> qualifiedEventStream;

    @Override
    public Qualifier useStream(Sinks.Many<GamepadEvent> stream) {
        qualifiedEventStream = stream;
        return this::qualify;
    }

    GamepadEvent toGamepadEventWith(ButtonClick q) {
        String name = q.getRelease().getName();
        return GamepadEvent.builder()
                .type(InputControl.resolve(name))
                .longPress(computeIsLongPress(q))
                .modifiers(convertModifiers(q))
                .eventName(name)
                .device(q.getDevice())
                .build();
    }

    Set<InputControl> convertModifiers(ButtonClick click) {
        return click.getModifiers().stream()
                .map(InputControl::resolve)
                .collect(Collectors.toSet());
    }

    boolean computeIsLongPress(ButtonClick tvPair) {
        return tvPair.getRelease().getTime() - tvPair.getPush().getTime() > longStep;
    }
}
