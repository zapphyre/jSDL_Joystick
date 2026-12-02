package org.asmus.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Optional;

/**
 * Type-safe identity of any physical or virtual control across all supported input devices.
 * Enables exhaustive pattern matching in downstream consumers without collapsing non-gamepad
 * controls into {@link EButtonAxisMapping#OTHER}.
 */
public sealed interface InputControl
        permits EButtonAxisMapping, ELoupedeckControl, CustomControl {

    @JsonValue
    String getMapping();

    boolean isAnalog();

    /**
     * Resolves a control mapping name to a known enum constant ({@link EButtonAxisMapping} or
     * {@link ELoupedeckControl}), falling back to {@link CustomControl} so unknown/custom controls
     * preserve their distinct identity.
     */
    @JsonCreator
    static InputControl resolve(String name) {
        return Optional.ofNullable(name)
                .flatMap(InputControlRegistry::find)
                .orElseGet(() -> new CustomControl(Optional.ofNullable(name).orElse("unknown"), false));
    }

    static Optional<InputControl> find(String name) {
        return Optional.ofNullable(name)
                .flatMap(InputControlRegistry::find);
    }
}
