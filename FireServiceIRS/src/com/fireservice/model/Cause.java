package com.fireservice.model;

/** Cause recorded in the post-incident report. */
public enum Cause {
    ELECTRICAL_FAULT("Electrical fault"),
    COOKING("Cooking / kitchen"),
    SMOKING("Smoking materials"),
    CANDLE_OPEN_FLAME("Candle / open flame"),
    GAS_LEAK("Gas leak"),
    VEHICLE_FAULT("Vehicle fault / crash"),
    OPEN_BURNING("Open / refuse burning"),
    ARSON("Suspected arson"),
    NATURAL("Natural (lightning, flood)"),
    FALSE_ALARM("False alarm"),
    UNDETERMINED("Undetermined"),
    OTHER("Other");

    private final String label;

    Cause(String label) {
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
