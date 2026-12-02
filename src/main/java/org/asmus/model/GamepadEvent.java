package org.asmus.model;

import lombok.Builder;
import lombok.Value;
import lombok.With;

import java.util.HashSet;
import java.util.Set;

@With
@Value
@Builder
public class GamepadEvent {

    InputControl control;
    EButtonAxisMapping type;
    String eventName;
    @Builder.Default
    EMultiplicity multiplicity = EMultiplicity.CLICK;
    boolean longPress;
    @Builder.Default
    Set<EButtonAxisMapping> modifiers = new HashSet<>();
    @Builder.Default
    Set<InputControl> modifierControls = new HashSet<>();
    ELogicalEventType logicalEventType;

    @Builder.Default
    EQualificationType qualified = EQualificationType.PUSH;

    int position;

    GamepadDevice device;
}
