package org.asmus.builder.closure.button;

import org.asmus.model.InputControl;

import java.util.List;

@FunctionalInterface
public interface ButtonGroup {

    OsDevice buttons(List<InputControl> buttons);
}
