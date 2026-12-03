package org.asmus.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.asmus.loupedeck.compat.ButtonStateTracker;
import org.asmus.loupedeck.compat.RotationPulses;
import org.asmus.loupedeck.mapping.ControlMapping;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputControlTest {

    @Test
    void resolvesBothCanonicalCodesAndRawDriverMappingsWithoutCollision() {
        assertEquals(EButtonAxisMapping.BUMPER_LEFT, InputControl.resolve("BUMPER_LEFT"));
        assertEquals(EButtonAxisMapping.BUMPER_LEFT, InputControl.resolve("leftshoulder"));

        assertEquals(EButtonAxisMapping.UP, InputControl.resolve("UP"));
        assertEquals(EButtonAxisMapping.UP, InputControl.resolve("dpup"));
        assertEquals(ELoupedeckControl.ARROW_UP, InputControl.resolve("ARROW_UP"));
        assertEquals(ELoupedeckControl.ARROW_UP, InputControl.resolve("up"));

        assertEquals(ELoupedeckControl.UNDO, InputControl.resolve("UNDO"));
        assertEquals(ELoupedeckControl.UNDO, InputControl.resolve("undo"));
        assertEquals(ELoupedeckControl.CONTRAST_CW, InputControl.resolve("CONTRAST_CW"));
        assertEquals(ELoupedeckControl.CONTRAST_CW, InputControl.resolve("contrast_cw"));

        assertEquals(new CustomControl("my_macro", false), InputControl.resolve("my_macro"));
    }

    @Test
    void categorizesControlsCleanly() {
        assertTrue(EButtonAxisMapping.A.isButton());
        assertTrue(ELoupedeckControl.UNDO.isButton());
        assertTrue(ELoupedeckControl.CONTRAST.isButton());
        assertFalse(ELoupedeckControl.CONTRAST_CW.isButton());
        assertTrue(ELoupedeckControl.CONTRAST_CW.isRotary());
        assertTrue(EButtonAxisMapping.UP.isDpad());
        assertFalse(EButtonAxisMapping.UP.isButton());
        assertFalse(EButtonAxisMapping.TRIGGER_LEFT.isButton());
        assertFalse(EButtonAxisMapping.LEFT_STICK_X.isButton());
    }

    @Test
    void everyBundledLoupedeckControlMapsToAnEnumConstant() {
        List<String> allLoupedeckNames = ButtonStateTracker
                .buttonNames(ControlMapping.loupedeckPlus(), true, new RotationPulses())
                .toList();

        assertEquals(106, allLoupedeckNames.size());
        allLoupedeckNames.forEach(name ->
                assertInstanceOf(ELoupedeckControl.class, InputControl.resolve(name), "unmapped: " + name));
    }

    @Test
    void supportsExhaustivePatternMatchingAndJacksonRoundTripUsingCanonicalCode() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        String json = mapper.writeValueAsString(ELoupedeckControl.FN);
        assertEquals("\"FN\"", json);
        InputControl control = mapper.readValue(json, InputControl.class);
        assertEquals(ELoupedeckControl.FN, control);

        String label = switch (control) {
            case EButtonAxisMapping g -> "gamepad:" + g.name();
            case ELoupedeckControl l -> "loupedeck:" + l.name();
            case CustomControl c -> "custom:" + c.mapping();
        };
        assertEquals("loupedeck:FN", label);
        assertTrue(InputControl.find("nonexistent").isEmpty());
    }
}
