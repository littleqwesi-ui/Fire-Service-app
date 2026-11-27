package com.fireservice.model;

/** Kind of fire-service vehicle / team. */
public enum UnitType {
    ENGINE("Fire Engine"),
    LADDER("Aerial Ladder"),
    TANKER("Water Tanker"),
    RESCUE("Rescue Tender"),
    HAZMAT("Hazmat Unit"),
    AMBULANCE("Ambulance");

    private final String label;

    UnitType(String label) {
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
