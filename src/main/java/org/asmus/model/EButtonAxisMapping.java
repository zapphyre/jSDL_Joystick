package org.asmus.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static org.asmus.model.EControlCategory.*;

@Getter
@RequiredArgsConstructor
public enum EButtonAxisMapping implements InputControl {

    A("a", false, BUTTON),
    B("b", false, BUTTON),
    X("x", false, BUTTON),
    Y("y", false, BUTTON),

    SELECT("back", false, BUTTON),
    START("start", false, BUTTON),

    LEFT_STICK_CLICK("leftstick", false, BUTTON),
    RIGHT_STICK_CLICK("rightstick", false, BUTTON),

    BUMPER_LEFT("leftshoulder", false, BUTTON),
    BUMPER_RIGHT("rightshoulder", false, BUTTON),

    OTHER("other", false, BUTTON),

    UP("dpup", false, DPAD),
    DOWN("dpdown", false, DPAD),
    LEFT("dpleft", false, DPAD),
    RIGHT("dpright", false, DPAD),

    LEFT_STICK_X(NamingConstants.LEFT_STICK_X, true, AXIS),
    LEFT_STICK_Y(NamingConstants.LEFT_STICK_Y, true, AXIS),
    RIGHT_STICK_X(NamingConstants.RIGHT_STICK_X, true, AXIS),
    RIGHT_STICK_Y(NamingConstants.RIGHT_STICK_Y, true, AXIS),

    TRIGGER_LEFT(NamingConstants.LEFT_TRIGGER, true, TRIGGER),
    TRIGGER_RIGHT(NamingConstants.RIGHT_TRIGGER, true, TRIGGER),

    ;

    final String mapping;
    final boolean analog;
    final EControlCategory category;

    @Override
    public String getCode() {
        return name();
    }

    public static EButtonAxisMapping getByEnumName(String name) {
        for (EButtonAxisMapping mapping : values()) {
            if (mapping.name().equalsIgnoreCase(name)) {
                return mapping;
            }
        }

        throw new IllegalArgumentException("Unknown button axis " + name);
    }

    public static EButtonAxisMapping getByMappingName(final String name) {
        for (EButtonAxisMapping value : EButtonAxisMapping.values()) {
            if (value.mapping.equals(name))
                return value;
        }

        return OTHER;
    }

    public static String getInternalByEnumName(String name) {
        for (EButtonAxisMapping value : EButtonAxisMapping.values()) {
            if (value.name().equals(name))
                return value.mapping;
        }

        return OTHER.mapping;
    }
}
