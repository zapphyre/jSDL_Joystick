package org.asmus.digitizer;

import lombok.RequiredArgsConstructor;
import org.asmus.model.EButtonAxisMapping;
import org.asmus.model.ELogicalEventType;
import org.asmus.model.GamepadEvent;
import org.asmus.model.PolarCoords;
import org.asmus.tool.Util;
import reactor.core.publisher.Sinks;

import java.util.function.Consumer;

@RequiredArgsConstructor
public class AxisDigitizer {

    private static final int THRESHOLD = 2_000;
    private final Sinks.Many<GamepadEvent> qualifiedEventStream;

    public Consumer<PolarCoords> digitize(EButtonAxisMapping x, int segments) {
        Segmentize segmentizer = Util.pieces(segments, 36_000, 0);
        return q -> qualifiedEventStream.tryEmitNext(GamepadEvent.builder()
                .control(x)
                .type(x)
                .logicalEventType(translateAxisMove(q))
                .position(segmentizer.segmentize((int) q.getRadius()))
                .build());
    }

    public static ELogicalEventType translateAxisMove(PolarCoords coords) {
        double theta = coords.getTheta();
        double r = coords.getRadius();

//        System.out.println("Theta: " + theta);
//        System.out.println("Radius: " + r);
        if (r < THRESHOLD) {
            return ELogicalEventType.CENTER;
        } else if (theta >= -0.785 && theta < 0.785) {
            return ELogicalEventType.RIGHT;
        } else if (theta >= 0.785 && theta < 2.356) {
            return ELogicalEventType.DOWN;
        } else if (theta >= -2.356 && theta < -0.785) {
            return ELogicalEventType.UP;
        }

        return ELogicalEventType.LEFT;
    }

    ;
}
