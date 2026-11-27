package com.fireservice.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A single emergency call and everything that happened afterwards. */
public class Incident {
    // ---- call details (recorded by the dispatcher)
    private final String id;
    private IncidentType type;
    private Severity severity;
    private IncidentStatus status;
    private String address;
    private String area;
    private String landmark;
    private String callerName;
    private String callerPhone;
    private String description;
    private boolean peopleTrapped;
    private final LocalDateTime reportedAt;
    private final String reportedBy;

    // ---- response times (filled in automatically as the status changes)
    private LocalDateTime dispatchedAt;
    private LocalDateTime onSceneAt;
    private LocalDateTime controlledAt;
    private LocalDateTime closedAt;

    private final List<String> unitIds = new ArrayList<>();

    // ---- map pin and photos (optional)
    private double latitude = Double.NaN;
    private double longitude = Double.NaN;
    private final List<String> photos = new ArrayList<>();

    // ---- which region and fire station the call was routed to (optional)
    private GhanaRegion region;
    private String station = "";

    // ---- post-incident report (required to close)
    private Cause cause;
    private int injuries;
    private int fatalities;
    private long damageEstimate;
    private String officerInCharge = "";
    private String finalReport = "";
    private String cancelReason = "";

    private final List<TimelineEntry> timeline = new ArrayList<>();

    public Incident(String id, IncidentType type, Severity severity, IncidentStatus status,
                    String address, String area, String landmark, String callerName, String callerPhone,
                    String description, boolean peopleTrapped, LocalDateTime reportedAt, String reportedBy) {
        this.id = id;
        this.type = type;
        this.severity = severity;
        this.status = status;
        this.address = address;
        this.area = area == null ? "" : area;
        this.landmark = landmark == null ? "" : landmark;
        this.callerName = callerName == null ? "" : callerName;
        this.callerPhone = callerPhone == null ? "" : callerPhone;
        this.description = description;
        this.peopleTrapped = peopleTrapped;
        this.reportedAt = reportedAt;
        this.reportedBy = reportedBy;
    }

    /** Minutes from the call to the first unit arriving, or -1 if no unit has arrived yet. */
    public long responseMinutes() {
        if (onSceneAt == null) return -1;
        return Duration.between(reportedAt, onSceneAt).toMinutes();
    }

    /** Minutes since the call (for active incidents) or total duration (for finished ones). */
    public long elapsedMinutes() {
        LocalDateTime end = closedAt != null ? closedAt : LocalDateTime.now();
        return Math.max(0, Duration.between(reportedAt, end).toMinutes());
    }

    public String fullLocation() {
        StringBuilder sb = new StringBuilder(address);
        if (!area.isBlank()) sb.append(", ").append(area);
        if (region != null) sb.append(", ").append(region.fullName());
        return sb.toString();
    }

    public void log(LocalDateTime time, String user, String text) {
        timeline.add(new TimelineEntry(time, user, text));
    }

    // ---- unit assignment
    public List<String> getUnitIds() { return Collections.unmodifiableList(unitIds); }
    public void addUnit(String unitId) { if (!unitIds.contains(unitId)) unitIds.add(unitId); }
    public void removeUnit(String unitId) { unitIds.remove(unitId); }

    // ---- map pin
    public boolean hasCoordinates() { return !Double.isNaN(latitude) && !Double.isNaN(longitude); }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public void setCoordinates(double lat, double lon) { this.latitude = lat; this.longitude = lon; }

    // ---- region and responding station
    public GhanaRegion getRegion() { return region; }
    public void setRegion(GhanaRegion region) { this.region = region; }
    public String getStation() { return station; }
    public void setStation(String station) { this.station = station == null ? "" : station; }

    // ---- photos (paths relative to the data/photos folder)
    public List<String> getPhotos() { return Collections.unmodifiableList(photos); }
    public void addPhoto(String relativePath) { if (!photos.contains(relativePath)) photos.add(relativePath); }

    public List<TimelineEntry> getTimeline() { return Collections.unmodifiableList(timeline); }

    // ---- getters / setters
    public String getId() { return id; }
    public IncidentType getType() { return type; }
    public void setType(IncidentType type) { this.type = type; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }
    public String getCallerName() { return callerName; }
    public String getCallerPhone() { return callerPhone; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isPeopleTrapped() { return peopleTrapped; }
    public void setPeopleTrapped(boolean peopleTrapped) { this.peopleTrapped = peopleTrapped; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public String getReportedBy() { return reportedBy; }
    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime t) { this.dispatchedAt = t; }
    public LocalDateTime getOnSceneAt() { return onSceneAt; }
    public void setOnSceneAt(LocalDateTime t) { this.onSceneAt = t; }
    public LocalDateTime getControlledAt() { return controlledAt; }
    public void setControlledAt(LocalDateTime t) { this.controlledAt = t; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime t) { this.closedAt = t; }
    public Cause getCause() { return cause; }
    public void setCause(Cause cause) { this.cause = cause; }
    public int getInjuries() { return injuries; }
    public void setInjuries(int injuries) { this.injuries = injuries; }
    public int getFatalities() { return fatalities; }
    public void setFatalities(int fatalities) { this.fatalities = fatalities; }
    public long getDamageEstimate() { return damageEstimate; }
    public void setDamageEstimate(long damageEstimate) { this.damageEstimate = damageEstimate; }
    public String getOfficerInCharge() { return officerInCharge; }
    public void setOfficerInCharge(String s) { this.officerInCharge = s == null ? "" : s; }
    public String getFinalReport() { return finalReport; }
    public void setFinalReport(String s) { this.finalReport = s == null ? "" : s; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String s) { this.cancelReason = s == null ? "" : s; }
}
