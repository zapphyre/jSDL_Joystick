package org.asmus.service;

import org.asmus.model.AxisReading;
import org.asmus.model.SourceState;
import org.asmus.model.TimedValue;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * Common reactive contract for hardware input workers (Linux joysticks, Loupedeck+, ...).
 */
public interface InputWorker {

    Flux<List<TimedValue>> getButtonStream();

    Flux<AxisReading> getAxisStream();

    Flux<SourceState> getSourceStateStream();
}
