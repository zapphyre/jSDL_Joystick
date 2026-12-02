package org.asmus.model;

import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Package-private lookup holder keeping {@link InputControl} free from static-initializer cycles
 * with its permitted enum implementations.
 */
@UtilityClass
class InputControlRegistry {

    private static final Map<String, InputControl> BY_MAPPING = Stream.concat(
                    Arrays.stream(EButtonAxisMapping.values()).filter(c -> c != EButtonAxisMapping.OTHER),
                    Arrays.stream(ELoupedeckControl.values()))
            .collect(Collectors.toUnmodifiableMap(InputControl::getMapping, Function.identity()));

    Optional<InputControl> find(String name) {
        return Optional.ofNullable(BY_MAPPING.get(name));
    }
}
