package com.fireservice.model;

/** Where a unit is right now. */
public enum UnitStatus {
    AVAILABLE("Available"),
    DISPATCHED("Dispatched"),
    ON_SCENE("On Scene"),
    OUT_OF_SERVICE("Out of Service");

    private final String label;

    UnitStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
