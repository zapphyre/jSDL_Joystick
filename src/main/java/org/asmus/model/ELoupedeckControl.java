package org.asmus.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static org.asmus.model.EControlCategory.*;

/**
 * Built-in {@link InputControl} constants matching the bundled Loupedeck+ mapping
 * ({@code loupedeck-plus.properties}) including virtual clockwise/counter-clockwise rotation pulses.
 */
@Getter
@RequiredArgsConstructor
public enum ELoupedeckControl implements InputControl {

    // --- top row ---
    UNDO("undo", false, BUTTON),
    CUSTOM_MODE("custom_mode", false, BUTTON),
    CLR_BW("clr_bw", false, BUTTON),
    HUE("hue", false, BUTTON),
    P1("p1", false, BUTTON),
    P2("p2", false, BUTTON),
    P3("p3", false, BUTTON),
    P4("p4", false, BUTTON),
    P5("p5", false, BUTTON),
    P6("p6", false, BUTTON),
    P7("p7", false, BUTTON),
    P8("p8", false, BUTTON),
    BEFORE_AFTER("before_after", false, BUTTON),
    SCREEN_MODE("screen_mode", false, BUTTON),
    EXPORT("export", false, BUTTON),

    // --- left block ---
    REDO("redo", false, BUTTON),
    SAT("sat", false, BUTTON),
    LUM("lum", false, BUTTON),
    L1("l1", false, BUTTON),
    L2("l2", false, BUTTON),
    L3("l3", false, BUTTON),
    COL("col", false, BUTTON),

    // --- modifier row ---
    SHIFT("shift", false, BUTTON),
    CTRL("ctrl", false, BUTTON),
    CMD("cmd", false, BUTTON),
    ALT("alt", false, BUTTON),
    TAB("tab", false, BUTTON),

    // --- bottom row ---
    COPY("copy", false, BUTTON),
    PASTE("paste", false, BUTTON),
    FN("fn", false, BUTTON),
    C1("c1", false, BUTTON),
    C2("c2", false, BUTTON),
    C3("c3", false, BUTTON),
    C4("c4", false, BUTTON),
    C5("c5", false, BUTTON),
    C6("c6", false, BUTTON),

    // --- arrows (named ARROW_* so canonical codes never collide with gamepad DPAD UP/DOWN/LEFT/RIGHT) ---
    ARROW_UP("up", false, BUTTON),
    ARROW_DOWN("down", false, BUTTON),
    ARROW_LEFT("left", false, BUTTON),
    ARROW_RIGHT("right", false, BUTTON),

    // --- big dial ---
    CONTROL_DIAL("control_dial", true, KNOB),
    CONTROL_DIAL_CW("control_dial_cw", false, KNOB_PULSE),
    CONTROL_DIAL_CCW("control_dial_ccw", false, KNOB_PULSE),

    // --- 8 HSL rollers ---
    HSL_RED("hsl_red", true, KNOB),
    HSL_RED_CW("hsl_red_cw", false, KNOB_PULSE),
    HSL_RED_CCW("hsl_red_ccw", false, KNOB_PULSE),

    HSL_ORANGE("hsl_orange", true, KNOB),
    HSL_ORANGE_CW("hsl_orange_cw", false, KNOB_PULSE),
    HSL_ORANGE_CCW("hsl_orange_ccw", false, KNOB_PULSE),

    HSL_YELLOW("hsl_yellow", true, KNOB),
    HSL_YELLOW_CW("hsl_yellow_cw", false, KNOB_PULSE),
    HSL_YELLOW_CCW("hsl_yellow_ccw", false, KNOB_PULSE),

    HSL_GREEN("hsl_green", true, KNOB),
    HSL_GREEN_CW("hsl_green_cw", false, KNOB_PULSE),
    HSL_GREEN_CCW("hsl_green_ccw", false, KNOB_PULSE),

    HSL_AQUA("hsl_aqua", true, KNOB),
    HSL_AQUA_CW("hsl_aqua_cw", false, KNOB_PULSE),
    HSL_AQUA_CCW("hsl_aqua_ccw", false, KNOB_PULSE),

    HSL_BLUE("hsl_blue", true, KNOB),
    HSL_BLUE_CW("hsl_blue_cw", false, KNOB_PULSE),
    HSL_BLUE_CCW("hsl_blue_ccw", false, KNOB_PULSE),

    HSL_PURPLE("hsl_purple", true, KNOB),
    HSL_PURPLE_CW("hsl_purple_cw", false, KNOB_PULSE),
    HSL_PURPLE_CCW("hsl_purple_ccw", false, KNOB_PULSE),

    HSL_MAGENTA("hsl_magenta", true, KNOB),
    HSL_MAGENTA_CW("hsl_magenta_cw", false, KNOB_PULSE),
    HSL_MAGENTA_CCW("hsl_magenta_ccw", false, KNOB_PULSE),

    // --- right block ---
    TEMPERATURE("temperature", true, KNOB),
    TEMPERATURE_CW("temperature_cw", false, KNOB_PULSE),
    TEMPERATURE_CCW("temperature_ccw", false, KNOB_PULSE),

    TINT("tint", true, KNOB),
    TINT_CW("tint_cw", false, KNOB_PULSE),
    TINT_CCW("tint_ccw", false, KNOB_PULSE),

    VIBRANCE("vibrance", true, KNOB),
    VIBRANCE_CW("vibrance_cw", false, KNOB_PULSE),
    VIBRANCE_CCW("vibrance_ccw", false, KNOB_PULSE),

    SATURATION("saturation", true, KNOB),
    SATURATION_CW("saturation_cw", false, KNOB_PULSE),
    SATURATION_CCW("saturation_ccw", false, KNOB_PULSE),

    // --- middle ---
    D1("d1", true, KNOB),
    D1_CW("d1_cw", false, KNOB_PULSE),
    D1_CCW("d1_ccw", false, KNOB_PULSE),

    CONTRAST("contrast", true, KNOB),
    CONTRAST_CW("contrast_cw", false, KNOB_PULSE),
    CONTRAST_CCW("contrast_ccw", false, KNOB_PULSE),

    CLARITY("clarity", true, KNOB),
    CLARITY_CW("clarity_cw", false, KNOB_PULSE),
    CLARITY_CCW("clarity_ccw", false, KNOB_PULSE),

    SHADOWS("shadows", true, KNOB),
    SHADOWS_CW("shadows_cw", false, KNOB_PULSE),
    SHADOWS_CCW("shadows_ccw", false, KNOB_PULSE),

    HIGHLIGHTS("highlights", true, KNOB),
    HIGHLIGHTS_CW("highlights_cw", false, KNOB_PULSE),
    HIGHLIGHTS_CCW("highlights_ccw", false, KNOB_PULSE),

    // --- bottom ---
    EXPOSURE("exposure", true, KNOB),
    EXPOSURE_CW("exposure_cw", false, KNOB_PULSE),
    EXPOSURE_CCW("exposure_ccw", false, KNOB_PULSE),

    BLACKS("blacks", true, KNOB),
    BLACKS_CW("blacks_cw", false, KNOB_PULSE),
    BLACKS_CCW("blacks_ccw", false, KNOB_PULSE),

    WHITES("whites", true, KNOB),
    WHITES_CW("whites_cw", false, KNOB_PULSE),
    WHITES_CCW("whites_ccw", false, KNOB_PULSE),

    D2("d2", true, KNOB),
    D2_CW("d2_cw", false, KNOB_PULSE),
    D2_CCW("d2_ccw", false, KNOB_PULSE),

    ;

    final String mapping;
    final boolean analog;
    final EControlCategory category;

    @Override
    public String getCode() {
        return name();
    }
}
