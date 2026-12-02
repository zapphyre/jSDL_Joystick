package org.asmus.component;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.asmus.model.ButtonClick;
import org.asmus.model.EButtonAxisMapping;
import org.asmus.model.EMultiplicity;
import org.asmus.model.GamepadEvent;
import org.asmus.model.InputControl;
import reactor.core.publisher.Sinks;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Value
@RequiredArgsConstructor
public class EventQualificator {

    Map<ButtonClick, ScheduledFuture<?>> scheduledActionsMap = new HashMap<>();
    long longStep = 210;

    Sinks.Many<GamepadEvent> output;

    public void qualify(ButtonClick evt) {
        if (scheduledActionsMap.containsKey(evt)) {
            scheduledActionsMap.get(evt).cancel(true);

            output.tryEmitNext(toGamepadEventWith(EMultiplicity.DOUBLE).apply(evt));

            scheduledActionsMap.remove(evt);
            return;
        }

        ScheduledFuture<?> future = Executors.newSingleThreadScheduledExecutor().schedule(() -> {
            output.tryEmitNext(toGamepadEventWith(EMultiplicity.CLICK).apply(evt));

            scheduledActionsMap.remove(evt);
        }, 200, TimeUnit.MILLISECONDS);

        scheduledActionsMap.put(evt, future);
    }

    Function<ButtonClick, GamepadEvent> toGamepadEventWith(EMultiplicity multiplicity) {
        return q -> {
            String name = q.getRelease().getName();
            return GamepadEvent.builder()
                    .control(InputControl.resolve(name))
                    .type(EButtonAxisMapping.getByMappingName(name))
                    .multiplicity(multiplicity)
                    .longPress(computeIsLongPress(q))
                    .modifiers(convertModifiers(q))
                    .modifierControls(convertModifierControls(q))
                    .eventName(name)
                    .position(1)
                    .build();
        };
    }

    Set<EButtonAxisMapping> convertModifiers(ButtonClick click) {
        return click.getModifiers().stream()
                .map(EButtonAxisMapping::getByMappingName)
                .collect(Collectors.toSet());
    }

    Set<InputControl> convertModifierControls(ButtonClick click) {
        return click.getModifiers().stream()
                .map(InputControl::resolve)
                .collect(Collectors.toSet());
    }

    boolean computeIsLongPress(ButtonClick tvPair) {
        return false;
    }
}
