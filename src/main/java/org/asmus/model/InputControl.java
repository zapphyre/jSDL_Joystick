package org.asmus.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Optional;

/**
 * Unified, type-safe identity of any control across all supported input devices.
 * <p>
 * {@link #getCode()} is the canonical unique key used for persistence/JSON/UI (e.g. {@code BUMPER_LEFT},
 * {@code UNDO}, {@code CONTRAST_CW}); {@link #getMapping()} is the raw wire name coming from SDL/MIDI
 * drivers (e.g. {@code leftshoulder}, {@code undo}, {@code contrast_cw}). {@link #resolve(String)}
 * accepts both forms.
 */
public sealed interface InputControl
        permits EButtonAxisMapping, ELoupedeckControl, CustomControl {

    @JsonValue
    String getCode();

    String getMapping();

    boolean isAnalog();

    EControlCategory getCategory();

    default boolean isButton() {
        return switch (getCategory()) {
            case BUTTON, KNOB -> true;
            case DPAD, AXIS, TRIGGER, KNOB_PULSE -> false;
        };
    }

    default boolean isDpad() {
        return getCategory() == EControlCategory.DPAD;
    }

    default boolean isRotary() {
        return getCategory() == EControlCategory.KNOB_PULSE;
    }

    @JsonCreator
    static InputControl resolve(String name) {
        return Optional.ofNullable(name)
                .flatMap(InputControlRegistry::find)
                .orElseGet(() -> new CustomControl(Optional.ofNullable(name).orElse("unknown"), false, EControlCategory.BUTTON));
    }

    static Optional<InputControl> find(String name) {
        return Optional.ofNullable(name)
                .flatMap(InputControlRegistry::find);
    }
}
