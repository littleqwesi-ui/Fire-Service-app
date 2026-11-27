package com.fireservice.model;

/** The kind of emergency. */
public enum IncidentType {
    STRUCTURE_FIRE("Building / Structure Fire"),
    VEHICLE_FIRE("Vehicle Fire"),
    BUSH_FIRE("Bush / Grass Fire"),
    ELECTRICAL_FIRE("Electrical Fire"),
    GAS_LEAK("Gas Leak / LPG"),
    HAZMAT("Hazardous Materials"),
    ROAD_ACCIDENT("Road Traffic Collision"),
    RESCUE("Rescue (trapped / collapse)"),
    FLOOD("Flood / Water Rescue"),
    OTHER("Other Emergency");

    private final String label;

    IncidentType(String label) {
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
