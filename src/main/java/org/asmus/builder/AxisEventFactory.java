package org.asmus.builder;

import lombok.experimental.UtilityClass;
import org.asmus.builder.closure.axis.PolarCoordsProducer;
import org.asmus.model.AxisReading;
import org.asmus.model.EButtonAxisMapping;
import org.asmus.model.NamingConstants;
import org.asmus.model.TriggerPosition;
import org.asmus.service.JoyWorker;
import org.asmus.tool.EventMapper;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static org.asmus.builder.IntrospectedEventFactory.actionFor;

@UtilityClass
public class AxisEventFactory {

    public PolarCoordsProducer leftStickStream() {
        return q -> q.getAxisStream()
                .filter(shouldPass(NamingConstants.LEFT_STICK_X, NamingConstants.LEFT_STICK_Y, new AtomicBoolean()))
                .map(EventMapper.translateAxis(NamingConstants.LEFT_STICK_X, NamingConstants.LEFT_STICK_Y));
    }

    public PolarCoordsProducer rightStickStream() {
        return q -> q.getAxisStream()
                .filter(shouldPass(NamingConstants.RIGHT_STICK_X, NamingConstants.RIGHT_STICK_Y, new AtomicBoolean()))
                .map(EventMapper.translateAxis(NamingConstants.RIGHT_STICK_X, NamingConstants.RIGHT_STICK_Y));
    }

    static Predicate<AxisReading> hasAxes(String xAxis, String yAxis) {
        return r -> Optional.ofNullable(r)
                .map(AxisReading::values)
                .filter(c -> c.containsKey(xAxis) && c.containsKey(yAxis))
                .isPresent();
    }

    static Predicate<AxisReading> shouldPass(String xAxis, String yAxis, AtomicBoolean zeroState) {
        return hasAxes(xAxis, yAxis).and(r -> {
            Map<String, Integer> coords = r.values();
            return coords.get(xAxis) == 0 && coords.get(yAxis) == 0
                    ? !zeroState.getAndSet(true)
                    : resetZeroState(zeroState);
        });
    }

    static boolean resetZeroState(AtomicBoolean zeroState) {
        zeroState.set(false);
        return true;
    }

}
