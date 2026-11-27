package com.fireservice.model;

/** The life cycle of an incident. The first five are the normal order; CANCELLED is a side exit. */
public enum IncidentStatus {
    REPORTED("Reported"),
    DISPATCHED("Dispatched"),
    ON_SCENE("On Scene"),
    UNDER_CONTROL("Under Control"),
    CLOSED("Closed"),
    CANCELLED("Cancelled");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Still needs attention (not closed or cancelled). */
    public boolean isActive() {
        return this != CLOSED && this != CANCELLED;
    }

    @Override
    public String toString() {
        return label;
    }
}
