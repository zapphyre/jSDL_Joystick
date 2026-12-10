package org.asmus.builder;

import org.asmus.model.AxisReading;
import org.asmus.model.ELoupedeckControl;
import org.asmus.model.EMultiplicity;
import org.asmus.model.EQualificationType;
import org.asmus.model.GamepadDevice;
import org.asmus.model.GamepadEvent;
import org.asmus.model.InputValue;
import org.asmus.model.PolarCoords;
import org.asmus.model.RotaryStep;
import org.asmus.model.TimedValue;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntrospectedEventFactoryRotaryTest {

    private static final GamepadDevice LOUPEDECK = new GamepadDevice("Loupedeck+", "/dev/snd/midiC2D0");

    @Test
    void emitsOneImmediateRotaryEventPerDeltaWithoutTimedQualifiers() {
        IntrospectedEventFactory factory = new IntrospectedEventFactory();
        List<GamepadEvent> events = new ArrayList<>();
        factory.getButtonEventStream().subscribe(events::add);

        factory.getRotaryStream().processRotaryEvents(new RotaryStep("d1", 3, LOUPEDECK));
        factory.getRotaryStream().processRotaryEvents(new RotaryStep("d1", -2, LOUPEDECK));
        factory.getRotaryStream().processRotaryEvents(new RotaryStep("d1", 0, LOUPEDECK));

        assertEquals(5, events.size());
        assertEquals(List.of(
                ELoupedeckControl.D1_CW,
                ELoupedeckControl.D1_CW,
                ELoupedeckControl.D1_CW,
                ELoupedeckControl.D1_CCW,
                ELoupedeckControl.D1_CCW
        ), events.stream().map(GamepadEvent::getType).toList());

        assertTrue(events.stream().allMatch(e -> e.getQualified() == EQualificationType.PUSH));
        assertTrue(events.stream().allMatch(e -> e.getMultiplicity() == EMultiplicity.CLICK));
        assertTrue(events.stream().allMatch(e -> e.getDevice().equals(LOUPEDECK)));
        assertTrue(events.stream().noneMatch(GamepadEvent::isLongPress));
    }

    @Test
    void amendsRotaryEventsWithHeldModifiersAndResetsModifierRelease() {
        IntrospectedEventFactory factory = new IntrospectedEventFactory();
        List<GamepadEvent> events = new ArrayList<>();
        factory.getButtonEventStream().subscribe(events::add);

        var buttons = factory.getButtonStream();
        var rotary = factory.getRotaryStream();

        buttons.processButtonEvents(List.of(new TimedValue(new InputValue<>(true, "fn", LOUPEDECK))));
        rotary.processRotaryEvents(new RotaryStep("d1", 2, LOUPEDECK));
        buttons.processButtonEvents(List.of(new TimedValue(new InputValue<>(false, "fn", LOUPEDECK))));

        List<GamepadEvent> rotaryEvents = events.stream()
                .filter(e -> e.getType().isRotary())
                .toList();
        assertEquals(2, rotaryEvents.size());
        assertTrue(rotaryEvents.stream().allMatch(e -> e.getModifiers().equals(Set.of(ELoupedeckControl.FN))));

        boolean fnReleaseEmitted = events.stream()
                .anyMatch(e -> e.getType() == ELoupedeckControl.FN && e.getQualified() == EQualificationType.RELEASE);
        assertFalse(fnReleaseEmitted);
    }

    @Test
    void axisProcessorsIgnoreReadingsMissingStickAxesWithoutNpe() {
        AxisEventProcessorFactory axisFactory = new AxisEventProcessorFactory();
        List<PolarCoords> left = new ArrayList<>();
        List<PolarCoords> right = new ArrayList<>();
        axisFactory.leftPolarFlux().subscribe(left::add);
        axisFactory.rightPolarFlux().subscribe(right::add);

        AxisReading nonStickReading = new AxisReading(Map.of("contrast", 1024), LOUPEDECK);
        axisFactory.leftStickStream().processArrowEvents(nonStickReading);
        axisFactory.reightStickStream().processArrowEvents(nonStickReading);

        assertTrue(left.isEmpty());
        assertTrue(right.isEmpty());
    }
}
