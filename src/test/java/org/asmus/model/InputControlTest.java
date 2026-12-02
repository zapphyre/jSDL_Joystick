package org.asmus.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.asmus.loupedeck.compat.ButtonStateTracker;
import org.asmus.loupedeck.compat.RotationPulses;
import org.asmus.loupedeck.mapping.ControlMapping;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputControlTest {

    @Test
    void resolvesGamepadLoupedeckAndCustomControls() {
        assertEquals(EButtonAxisMapping.A, InputControl.resolve("a"));
        assertEquals(ELoupedeckControl.UNDO, InputControl.resolve("undo"));
        assertEquals(ELoupedeckControl.CONTRAST_CW, InputControl.resolve("contrast_cw"));
        assertEquals(new CustomControl("my_macro", false), InputControl.resolve("my_macro"));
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
    void supportsExhaustivePatternMatchingAndJacksonRoundTrip() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        InputControl control = mapper.readValue(mapper.writeValueAsString(ELoupedeckControl.FN), InputControl.class);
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
