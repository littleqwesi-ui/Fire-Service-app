package com.fireservice.model;

/** A fire engine, ladder, ambulance etc. that can be sent to incidents. */
public class Unit {
    private final String id;          // short code, e.g. "E1"
    private String callSign;          // e.g. "Engine 1"
    private UnitType type;
    private String station;
    private int crewSize;
    private UnitStatus status;
    private String currentIncidentId; // empty when not assigned

    public Unit(String id, String callSign, UnitType type, String station, int crewSize,
                UnitStatus status, String currentIncidentId) {
        this.id = id;
        this.callSign = callSign;
        this.type = type;
        this.station = station;
        this.crewSize = crewSize;
        this.status = status;
        this.currentIncidentId = currentIncidentId == null ? "" : currentIncidentId;
    }

    public boolean isAvailable() {
        return status == UnitStatus.AVAILABLE;
    }

    /** e.g. "Engine 1 (Fire Engine, Central Station)" */
    public String describe() {
        return callSign + "  •  " + type.label() + "  •  " + station;
    }

    public String getId() { return id; }
    public String getCallSign() { return callSign; }
    public void setCallSign(String callSign) { this.callSign = callSign; }
    public UnitType getType() { return type; }
    public void setType(UnitType type) { this.type = type; }
    public String getStation() { return station; }
    public void setStation(String station) { this.station = station; }
    public int getCrewSize() { return crewSize; }
    public void setCrewSize(int crewSize) { this.crewSize = crewSize; }
    public UnitStatus getStatus() { return status; }
    public void setStatus(UnitStatus status) { this.status = status; }
    public String getCurrentIncidentId() { return currentIncidentId; }
    public void setCurrentIncidentId(String id) { this.currentIncidentId = id == null ? "" : id; }

    @Override
    public String toString() {
        return callSign;
    }
}
