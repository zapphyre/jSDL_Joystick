package org.asmus.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Built-in {@link InputControl} constants matching the bundled Loupedeck+ mapping
 * ({@code loupedeck-plus.properties}) including virtual clockwise/counter-clockwise rotation pulses.
 */
@Getter
@RequiredArgsConstructor
public enum ELoupedeckControl implements InputControl {

    // --- top row ---
    UNDO("undo", false),
    CUSTOM_MODE("custom_mode", false),
    CLR_BW("clr_bw", false),
    HUE("hue", false),
    P1("p1", false),
    P2("p2", false),
    P3("p3", false),
    P4("p4", false),
    P5("p5", false),
    P6("p6", false),
    P7("p7", false),
    P8("p8", false),
    BEFORE_AFTER("before_after", false),
    SCREEN_MODE("screen_mode", false),
    EXPORT("export", false),

    // --- left block ---
    REDO("redo", false),
    SAT("sat", false),
    LUM("lum", false),
    L1("l1", false),
    L2("l2", false),
    L3("l3", false),
    COL("col", false),

    // --- modifier row ---
    SHIFT("shift", false),
    CTRL("ctrl", false),
    CMD("cmd", false),
    ALT("alt", false),
    TAB("tab", false),

    // --- bottom row ---
    COPY("copy", false),
    PASTE("paste", false),
    FN("fn", false),
    C1("c1", false),
    C2("c2", false),
    C3("c3", false),
    C4("c4", false),
    C5("c5", false),
    C6("c6", false),

    // --- arrows ---
    UP("up", false),
    DOWN("down", false),
    LEFT("left", false),
    RIGHT("right", false),

    // --- big dial ---
    CONTROL_DIAL("control_dial", true),
    CONTROL_DIAL_CW("control_dial_cw", false),
    CONTROL_DIAL_CCW("control_dial_ccw", false),

    // --- 8 HSL rollers ---
    HSL_RED("hsl_red", true),
    HSL_RED_CW("hsl_red_cw", false),
    HSL_RED_CCW("hsl_red_ccw", false),

    HSL_ORANGE("hsl_orange", true),
    HSL_ORANGE_CW("hsl_orange_cw", false),
    HSL_ORANGE_CCW("hsl_orange_ccw", false),

    HSL_YELLOW("hsl_yellow", true),
    HSL_YELLOW_CW("hsl_yellow_cw", false),
    HSL_YELLOW_CCW("hsl_yellow_ccw", false),

    HSL_GREEN("hsl_green", true),
    HSL_GREEN_CW("hsl_green_cw", false),
    HSL_GREEN_CCW("hsl_green_ccw", false),

    HSL_AQUA("hsl_aqua", true),
    HSL_AQUA_CW("hsl_aqua_cw", false),
    HSL_AQUA_CCW("hsl_aqua_ccw", false),

    HSL_BLUE("hsl_blue", true),
    HSL_BLUE_CW("hsl_blue_cw", false),
    HSL_BLUE_CCW("hsl_blue_ccw", false),

    HSL_PURPLE("hsl_purple", true),
    HSL_PURPLE_CW("hsl_purple_cw", false),
    HSL_PURPLE_CCW("hsl_purple_ccw", false),

    HSL_MAGENTA("hsl_magenta", true),
    HSL_MAGENTA_CW("hsl_magenta_cw", false),
    HSL_MAGENTA_CCW("hsl_magenta_ccw", false),

    // --- right block ---
    TEMPERATURE("temperature", true),
    TEMPERATURE_CW("temperature_cw", false),
    TEMPERATURE_CCW("temperature_ccw", false),

    TINT("tint", true),
    TINT_CW("tint_cw", false),
    TINT_CCW("tint_ccw", false),

    VIBRANCE("vibrance", true),
    VIBRANCE_CW("vibrance_cw", false),
    VIBRANCE_CCW("vibrance_ccw", false),

    SATURATION("saturation", true),
    SATURATION_CW("saturation_cw", false),
    SATURATION_CCW("saturation_ccw", false),

    // --- middle ---
    D1("d1", true),
    D1_CW("d1_cw", false),
    D1_CCW("d1_ccw", false),

    CONTRAST("contrast", true),
    CONTRAST_CW("contrast_cw", false),
    CONTRAST_CCW("contrast_ccw", false),

    CLARITY("clarity", true),
    CLARITY_CW("clarity_cw", false),
    CLARITY_CCW("clarity_ccw", false),

    SHADOWS("shadows", true),
    SHADOWS_CW("shadows_cw", false),
    SHADOWS_CCW("shadows_ccw", false),

    HIGHLIGHTS("highlights", true),
    HIGHLIGHTS_CW("highlights_cw", false),
    HIGHLIGHTS_CCW("highlights_ccw", false),

    // --- bottom ---
    EXPOSURE("exposure", true),
    EXPOSURE_CW("exposure_cw", false),
    EXPOSURE_CCW("exposure_ccw", false),

    BLACKS("blacks", true),
    BLACKS_CW("blacks_cw", false),
    BLACKS_CCW("blacks_ccw", false),

    WHITES("whites", true),
    WHITES_CW("whites_cw", false),
    WHITES_CCW("whites_ccw", false),

    D2("d2", true),
    D2_CW("d2_cw", false),
    D2_CCW("d2_ccw", false),

    ;

    final String mapping;
    final boolean analog;
}
