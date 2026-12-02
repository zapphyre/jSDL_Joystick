package org.asmus.model;

/**
 * Fallback {@link InputControl} for custom-mapped or future device controls not declared in a built-in enum.
 */
public record CustomControl(String mapping, boolean analog, EControlCategory category) implements InputControl {

    public CustomControl(String mapping, boolean analog) {
        this(mapping, analog, analog ? EControlCategory.AXIS : EControlCategory.BUTTON);
    }

    @Override
    public String getCode() {
        return mapping;
    }

    @Override
    public String getMapping() {
        return mapping;
    }

    @Override
    public boolean isAnalog() {
        return analog;
    }

    @Override
    public EControlCategory getCategory() {
        return category;
    }
}
