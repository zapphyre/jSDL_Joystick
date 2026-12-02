package org.asmus.model;

/**
 * Fallback {@link InputControl} for user-defined or custom-mapped controls (e.g. from Loupedeck
 * {@code learn} mode or future devices) that are not declared in a built-in enum.
 */
public record CustomControl(String mapping, boolean analog) implements InputControl {

    @Override
    public String getMapping() {
        return mapping;
    }

    @Override
    public boolean isAnalog() {
        return analog;
    }
}
