package org.asmus.model;

import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Lookup holder indexing every built-in {@link InputControl} by both its canonical {@link InputControl#getCode()}
 * and its raw driver {@link InputControl#getMapping()}.
 */
@UtilityClass
class InputControlRegistry {

    private static final Map<String, InputControl> BY_KEY = Stream.concat(
                    Arrays.stream(EButtonAxisMapping.values()),
                    Arrays.stream(ELoupedeckControl.values()))
            .flatMap(c -> Stream.of(
                    Map.entry(c.getCode(), (InputControl) c),
                    Map.entry(c.getMapping(), (InputControl) c)))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a));

    Optional<InputControl> find(String name) {
        return Optional.ofNullable(BY_KEY.get(name));
    }
}
