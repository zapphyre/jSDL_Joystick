package org.asmus.model;

/**
 * High-level control category replacing fragile {@code Enum.ordinal()} range checks across devices.
 */
public enum EControlCategory {
    BUTTON,
    DPAD,
    AXIS,
    TRIGGER,
    KNOB,
    KNOB_PULSE
}
