package com.fireservice.service;

import com.fireservice.data.IncidentRepository;
import com.fireservice.data.UnitRepository;
import com.fireservice.model.Cause;
import com.fireservice.model.GhanaRegion;
import com.fireservice.model.Station;
import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.IncidentType;
import com.fireservice.model.Severity;
import com.fireservice.model.Unit;
import com.fireservice.model.UnitStatus;
import com.fireservice.model.UnitType;
import com.fireservice.model.User;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * All the rules for handling an incident live here, so every screen behaves the same way:
 * Reported → Dispatched → On Scene → Under Control → Closed (or Cancelled before arrival).
 * Every change is written to the incident's timeline and saved straight away.
 */
public class IncidentService {
    private final IncidentRepository incidents;
    private final UnitRepository units;
    private final List<Consumer<Incident>> alertListeners = new CopyOnWriteArrayList<>();

    public IncidentService(IncidentRepository incidents, UnitRepository units) {
        this.incidents = incidents;
        this.units = units;
    }

    private static LocalDateTime now() {
        return LocalDateTime.now().withNano(0);
    }

    // ------------------------------------------------------------------ queries

    public List<Incident> all() {
        return incidents.findAll();
    }

    /** Active incidents, most serious and oldest first. */
    public List<Incident> active() {
        List<Incident> list = new ArrayList<>();
        for (Incident i : incidents.findAll()) if (i.getStatus().isActive()) list.add(i);
        list.sort(Comparator.comparing(Incident::getSeverity).reversed().thenComparing(Incident::getReportedAt));
        return list;
    }

    public Optional<Incident> find(String id) {
        return incidents.findById(id);
    }

    public List<Unit> units() {
        return units.findAll();
    }

    public List<Unit> availableUnits() {
        return units.findAvailable();
    }

    public Optional<Unit> unit(String id) {
        return units.findById(id);
    }

    /** True while the unit is still working on this incident (not yet released). */
    public boolean isAssigned(Incident incident, Unit unit) {
        return incident.getId().equals(unit.getCurrentIncidentId());
    }

    /** Suggests which available units to send, based on the type of emergency. */
    public List<String> recommendedUnits(IncidentType type, boolean peopleTrapped) {
        return recommendedUnits(type, peopleTrapped, null);
    }

    /** Same, but units based at the responding station are picked first. */
    public List<String> recommendedUnits(IncidentType type, boolean peopleTrapped, String stationName) {
        List<UnitType> wanted = new ArrayList<>();
        switch (type) {
            case STRUCTURE_FIRE: wanted.add(UnitType.ENGINE); wanted.add(UnitType.ENGINE); wanted.add(UnitType.LADDER); break;
            case BUSH_FIRE: wanted.add(UnitType.ENGINE); wanted.add(UnitType.TANKER); break;
            case VEHICLE_FIRE: case ELECTRICAL_FIRE: wanted.add(UnitType.ENGINE); break;
            case GAS_LEAK: wanted.add(UnitType.ENGINE); wanted.add(UnitType.HAZMAT); break;
            case HAZMAT: wanted.add(UnitType.HAZMAT); wanted.add(UnitType.ENGINE); break;
            case ROAD_ACCIDENT: wanted.add(UnitType.RESCUE); wanted.add(UnitType.AMBULANCE); break;
            case RESCUE: case FLOOD: wanted.add(UnitType.RESCUE); break;
            default: wanted.add(UnitType.ENGINE);
        }
        if (peopleTrapped) {
            if (!wanted.contains(UnitType.RESCUE)) wanted.add(UnitType.RESCUE);
            if (!wanted.contains(UnitType.AMBULANCE)) wanted.add(UnitType.AMBULANCE);
        }
        List<String> picked = new ArrayList<>();
        List<Unit> free = units.findAvailable();
        if (stationName != null && !stationName.isBlank()) {
            free.sort(Comparator.comparing((Unit u) -> !u.getStation().equalsIgnoreCase(stationName.trim())));
        }
        for (UnitType t : wanted) {
            for (Unit u : free) {
                if (u.getType() == t && !picked.contains(u.getId())) {
                    picked.add(u.getId());
                    break;
                }
            }
        }
        return picked;
    }

    // ----------------------------------------------------------------- actions

    /** Logs a new emergency call. If units are given they are dispatched at the same time. */
    public Incident logIncident(IncidentType type, Severity severity, String address, String area, String landmark,
                                String callerName, String callerPhone, String description, boolean peopleTrapped,
                                List<String> unitIds, User user) throws IOException {
        return logIncident(type, severity, address, area, landmark, callerName, callerPhone, description,
                peopleTrapped, unitIds, user, null, null, null, null, null);
    }

    /**
     * Logs a new emergency call with an optional map pin and photos.
     * High and Critical incidents also raise an alert (see {@link #addAlertListener}).
     */
    public Incident logIncident(IncidentType type, Severity severity, String address, String area, String landmark,
                                String callerName, String callerPhone, String description, boolean peopleTrapped,
                                List<String> unitIds, User user, Double latitude, Double longitude,
                                List<File> photoFiles) throws IOException {
        return logIncident(type, severity, address, area, landmark, callerName, callerPhone, description,
                peopleTrapped, unitIds, user, latitude, longitude, photoFiles, null, null);
    }

    /**
     * Logs a new emergency call and routes it to a fire station. The station is the one given, otherwise the
     * nearest one to the map pin, otherwise the first station of the chosen region.
     */
    public Incident logIncident(IncidentType type, Severity severity, String address, String area, String landmark,
                                String callerName, String callerPhone, String description, boolean peopleTrapped,
                                List<String> unitIds, User user, Double latitude, Double longitude,
                                List<File> photoFiles, GhanaRegion region, String stationName) throws IOException {
        LocalDateTime t = now();
        Incident inc = new Incident(incidents.nextId(t.getYear()), type, severity, IncidentStatus.REPORTED,
                address.trim(), area.trim(), landmark.trim(), callerName.trim(), callerPhone.trim(),
                description.trim(), peopleTrapped, t, user.signature());
        inc.log(t, user.signature(), "Incident logged: " + type.label() + ", severity " + severity.label()
                + (peopleTrapped ? ". PEOPLE REPORTED TRAPPED." : "."));
        if (latitude != null && longitude != null) {
            inc.setCoordinates(latitude, longitude);
            inc.log(t, user.signature(), String.format(java.util.Locale.ENGLISH, "Map pin placed at %.5f, %.5f.", latitude, longitude));
        }
        Station st = GhanaStations.byName(stationName);
        boolean hasPin = latitude != null && longitude != null;
        if (st == null && hasPin) st = GhanaStations.nearest(latitude, longitude);
        if (st == null && region != null && !GhanaStations.inRegion(region).isEmpty()) st = GhanaStations.inRegion(region).get(0);
        if (region == null && st != null) region = st.region();
        inc.setRegion(region);
        inc.setStation(st == null ? "" : st.name());
        if (st != null) {
            inc.log(t, user.signature(), "Alert routed to " + st.name() + " (" + st.region().fullName() + ")"
                    + (hasPin ? String.format(java.util.Locale.ENGLISH, ", about %.1f km from the pin.", GhanaStations.distanceKm(st, latitude, longitude)) : "."));
        } else if (region != null) {
            inc.log(t, user.signature(), "Region set to " + region.fullName() + ". No station chosen.");
        }
        int saved = 0;
        if (photoFiles != null) {
            for (File f : photoFiles) {
                if (saved >= PhotoStore.MAX_PHOTOS) break;
                String rel = inc.getId() + "/photo-" + (saved + 1) + ".jpg";
                PhotoStore.saveAsJpeg(f, incidents.photoDir().resolve(rel));
                inc.addPhoto(rel);
                saved++;
            }
            if (saved > 0) inc.log(t, user.signature(), saved + (saved == 1 ? " photo attached." : " photos attached."));
        }
        incidents.put(inc);
        if (unitIds != null && !unitIds.isEmpty()) {
            assignUnits(inc, unitIds, user, t);
        }
        save();
        if (severity.compareTo(Severity.HIGH) >= 0) {
            for (Consumer<Incident> l : alertListeners) l.accept(inc);
        }
        return inc;
    }

    /** Full path of an attached photo. */
    public Path photoPath(String relative) {
        return incidents.photoDir().resolve(relative);
    }

    /** Called (on the thread that logged the incident) whenever a High or Critical incident is logged. */
    public void addAlertListener(Consumer<Incident> listener) {
        alertListeners.add(listener);
    }

    public void removeAlertListener(Consumer<Incident> listener) {
        alertListeners.remove(listener);
    }

    public void dispatch(Incident inc, List<String> unitIds, User user) throws IOException {
        if (!inc.getStatus().isActive()) throw new IllegalStateException("This incident is no longer active.");
        if (unitIds.isEmpty()) throw new IllegalArgumentException("Choose at least one unit to dispatch.");
        assignUnits(inc, unitIds, user, now());
        save();
    }

    private void assignUnits(Incident inc, List<String> unitIds, User user, LocalDateTime t) {
        List<String> names = new ArrayList<>();
        boolean alreadyOnScene = inc.getStatus() == IncidentStatus.ON_SCENE || inc.getStatus() == IncidentStatus.UNDER_CONTROL;
        for (String id : unitIds) {
            Unit u = units.findById(id).orElseThrow(() -> new IllegalArgumentException("Unknown unit " + id));
            if (!u.isAvailable()) throw new IllegalStateException(u.getCallSign() + " is not available.");
            u.setStatus(UnitStatus.DISPATCHED);
            u.setCurrentIncidentId(inc.getId());
            inc.addUnit(u.getId());
            names.add(u.getCallSign());
        }
        if (inc.getStatus() == IncidentStatus.REPORTED) {
            inc.setStatus(IncidentStatus.DISPATCHED);
            inc.setDispatchedAt(t);
        }
        inc.log(t, user.signature(), (alreadyOnScene ? "Additional units dispatched: " : "Units dispatched: ")
                + String.join(", ", names));
    }

    public void markOnScene(Incident inc, User user) throws IOException {
        require(inc, EnumSet.of(IncidentStatus.DISPATCHED), "Units can only arrive after they have been dispatched.");
        LocalDateTime t = now();
        inc.setStatus(IncidentStatus.ON_SCENE);
        inc.setOnSceneAt(t);
        for (Unit u : assignedUnits(inc)) u.setStatus(UnitStatus.ON_SCENE);
        inc.log(t, user.signature(), "First units on scene. Response time " + inc.responseMinutes() + " min.");
        save();
    }

    /** For a unit that was sent later and has now arrived. */
    public void unitArrived(Incident inc, Unit unit, User user) throws IOException {
        if (!isAssigned(inc, unit) || unit.getStatus() != UnitStatus.DISPATCHED) return;
        unit.setStatus(UnitStatus.ON_SCENE);
        inc.log(now(), user.signature(), unit.getCallSign() + " arrived on scene.");
        save();
    }

    public void markUnderControl(Incident inc, User user) throws IOException {
        require(inc, EnumSet.of(IncidentStatus.ON_SCENE), "An incident can only be under control once units are on scene.");
        LocalDateTime t = now();
        inc.setStatus(IncidentStatus.UNDER_CONTROL);
        inc.setControlledAt(t);
        inc.log(t, user.signature(), "Incident declared under control.");
        save();
    }

    /** Closes the incident with its post-incident report and sends all its units back to base. */
    public void close(Incident inc, Cause cause, int injuries, int fatalities, long damage,
                      String officer, String report, User user) throws IOException {
        require(inc, EnumSet.of(IncidentStatus.ON_SCENE, IncidentStatus.UNDER_CONTROL),
                "An incident can only be closed after units have reached the scene.");
        if (cause == null) throw new IllegalArgumentException("Please choose the cause.");
        if (injuries < 0 || fatalities < 0 || damage < 0) throw new IllegalArgumentException("Numbers cannot be negative.");
        if (officer == null || officer.isBlank()) throw new IllegalArgumentException("Please enter the officer in charge.");
        if (report == null || report.trim().length() < 20) {
            throw new IllegalArgumentException("Please write a short final report (at least 20 characters).");
        }
        LocalDateTime t = now();
        if (inc.getControlledAt() == null) inc.setControlledAt(t);
        inc.setCause(cause);
        inc.setInjuries(injuries);
        inc.setFatalities(fatalities);
        inc.setDamageEstimate(damage);
        inc.setOfficerInCharge(officer.trim());
        inc.setFinalReport(report.trim());
        inc.setStatus(IncidentStatus.CLOSED);
        inc.setClosedAt(t);
        releaseAll(inc);
        inc.log(t, user.signature(), "Incident closed. Cause: " + cause.label() + ". Injuries " + injuries
                + ", fatalities " + fatalities + ". All units released.");
        save();
    }

    /** For hoax calls, duplicates or calls resolved before anyone arrived. */
    public void cancel(Incident inc, String reason, User user) throws IOException {
        require(inc, EnumSet.of(IncidentStatus.REPORTED, IncidentStatus.DISPATCHED),
                "Only incidents that units have not reached yet can be cancelled. Close it with a final report instead.");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Please give a reason for cancelling.");
        LocalDateTime t = now();
        inc.setStatus(IncidentStatus.CANCELLED);
        inc.setCancelReason(reason.trim());
        inc.setClosedAt(t);
        releaseAll(inc);
        inc.log(t, user.signature(), "Incident cancelled: " + reason.trim());
        save();
    }

    public void releaseUnit(Incident inc, Unit unit, User user) throws IOException {
        if (!isAssigned(inc, unit)) return;
        unit.setStatus(UnitStatus.AVAILABLE);
        unit.setCurrentIncidentId("");
        inc.log(now(), user.signature(), unit.getCallSign() + " released and returning to " + unit.getStation() + ".");
        save();
    }

    public void addNote(Incident inc, String text, User user) throws IOException {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("The note is empty.");
        inc.log(now(), user.signature(), text.trim());
        save();
    }

    // -------------------------------------------------------------- unit admin

    public void setOutOfService(Unit unit, boolean outOfService) throws IOException {
        if (outOfService && !unit.isAvailable()) {
            throw new IllegalStateException(unit.getCallSign() + " is busy on " + unit.getCurrentIncidentId() + ". Release it first.");
        }
        unit.setStatus(outOfService ? UnitStatus.OUT_OF_SERVICE : UnitStatus.AVAILABLE);
        save();
    }

    public Unit addUnit(String id, String callSign, UnitType type, String station, int crew) throws IOException {
        String code = id == null ? "" : id.trim().toUpperCase(java.util.Locale.ROOT);
        if (!code.matches("[A-Z0-9-]{1,8}")) throw new IllegalArgumentException("The unit code must be 1-8 letters or numbers, e.g. E4.");
        if (units.exists(code)) throw new IllegalArgumentException("A unit with code " + code + " already exists.");
        validateUnit(callSign, station, crew);
        Unit u = new Unit(code, callSign.trim(), type, station.trim(), crew, UnitStatus.AVAILABLE, "");
        units.put(u);
        save();
        return u;
    }

    public void updateUnit(Unit u, String callSign, UnitType type, String station, int crew) throws IOException {
        validateUnit(callSign, station, crew);
        u.setCallSign(callSign.trim());
        u.setType(type);
        u.setStation(station.trim());
        u.setCrewSize(crew);
        save();
    }

    public void removeUnit(Unit u) throws IOException {
        if (!u.getCurrentIncidentId().isEmpty()) throw new IllegalStateException("Release " + u.getCallSign() + " from its incident first.");
        units.remove(u.getId());
        save();
    }

    private static void validateUnit(String callSign, String station, int crew) {
        if (callSign == null || callSign.isBlank()) throw new IllegalArgumentException("Please enter a call sign, e.g. Engine 4.");
        if (station == null || station.isBlank()) throw new IllegalArgumentException("Please enter the home station.");
        if (crew < 1 || crew > 20) throw new IllegalArgumentException("Crew size must be between 1 and 20.");
    }

    // ---------------------------------------------------------------- helpers

    private List<Unit> assignedUnits(Incident inc) {
        List<Unit> list = new ArrayList<>();
        for (String id : inc.getUnitIds()) units.findById(id).filter(u -> isAssigned(inc, u)).ifPresent(list::add);
        return list;
    }

    private void releaseAll(Incident inc) {
        for (Unit u : assignedUnits(inc)) {
            u.setStatus(UnitStatus.AVAILABLE);
            u.setCurrentIncidentId("");
        }
    }

    private static void require(Incident inc, Set<IncidentStatus> allowed, String message) {
        if (!allowed.contains(inc.getStatus())) throw new IllegalStateException(message);
    }

    private void save() throws IOException {
        incidents.saveAll();
        units.saveAll();
    }

    /** Used only by {@link SampleData}. */
    IncidentRepository incidentRepository() { return incidents; }
    UnitRepository unitRepository() { return units; }
}
