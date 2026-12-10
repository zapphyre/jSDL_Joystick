package org.asmus.builder.closure.button;

import org.asmus.model.RotaryStep;

@FunctionalInterface
public interface RawRotarySource {

    void processRotaryEvents(RotaryStep step);
}
