package com.fireservice.service;

import com.fireservice.data.IncidentRepository;
import com.fireservice.data.UnitRepository;
import com.fireservice.model.Cause;
import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.IncidentType;
import com.fireservice.model.Severity;
import com.fireservice.model.Station;
import com.fireservice.model.Unit;
import com.fireservice.model.UnitStatus;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Fills a brand-new installation with realistic example incidents, so the dashboard and
 * statistics have something to show. Delete the data folder to start with an empty system.
 */
public final class SampleData {
    private static final String BY = "Sample data";

    private SampleData() {}

    /** type, address, area, landmark, description, cause, units, latitude, longitude. All are made-up example calls in the Western Region. */
    private static final Object[][] CALLS = {
            {IncidentType.STRUCTURE_FIRE, "Block 14, Market Circle", "Takoradi", "Near the main market", "Smoke coming from the kitchen of a two-storey house.", Cause.COOKING, new String[]{"E1", "L1"}, 4.897, -1.758},
            {IncidentType.VEHICLE_FIRE, "Takoradi-Tarkwa Road", "Effia-Kwesimintsim", "Fuel station", "Trotro on fire at the roadside, passengers out.", Cause.VEHICLE_FAULT, new String[]{"E2"}, 4.930, -1.770},
            {IncidentType.BUSH_FIRE, "Farmland off the Agona Nkwanta road", "Agona Nkwanta", "Water tower", "Large grass fire spreading towards farmland.", Cause.OPEN_BURNING, new String[]{"E2", "T1"}, 4.883, -1.933},
            {IncidentType.ELECTRICAL_FIRE, "Sekondi Market, Block C", "Sekondi", "Main gate", "Sparks and smoke from a distribution board in the market.", Cause.ELECTRICAL_FAULT, new String[]{"E1"}, 4.934, -1.705},
            {IncidentType.GAS_LEAK, "LPG filling point, Anaji", "Anaji, Takoradi", "Primary school", "Strong smell of gas from an LPG cylinder store.", Cause.GAS_LEAK, new String[]{"E3", "H1"}, 4.915, -1.775},
            {IncidentType.ROAD_ACCIDENT, "Takoradi-Tarkwa Highway, Daboase junction", "Daboase", "Police barrier", "Two cars collided, one driver trapped.", Cause.VEHICLE_FAULT, new String[]{"R1", "A2"}, 5.200, -1.880},
            {IncidentType.STRUCTURE_FIRE, "Flat 3B, Airport Ridge apartments", "Takoradi", "Shopping mall", "Fire alarm sounding, smoke on third floor.", Cause.FALSE_ALARM, new String[]{"E1"}, 4.905, -1.760},
            {IncidentType.RESCUE, "Old warehouse, harbour area", "Takoradi Harbour", "Railway crossing", "Partial roof collapse, worker trapped.", Cause.OTHER, new String[]{"R1", "A1"}, 4.885, -1.740},
            {IncidentType.HAZMAT, "Chemical store, industrial area", "Tarkwa", "Container depot", "Chemical drums leaking after forklift accident.", Cause.OTHER, new String[]{"H1", "E3"}, 5.300, -1.990},
            {IncidentType.FLOOD, "Low-lying houses near the stream", "Kojokrom", "Footbridge", "Family stranded on roof after flash flood.", Cause.NATURAL, new String[]{"R1"}, 4.930, -1.730},
            {IncidentType.STRUCTURE_FIRE, "Church hall, Axim road", "Axim", "Clinic", "Fire in storage room at the back of the hall.", Cause.CANDLE_OPEN_FLAME, new String[]{"E3", "L1"}, 4.870, -2.240},
            {IncidentType.ELECTRICAL_FIRE, "Liberation Road", "Sekondi", "Bus terminal", "Burning smell and smoke from a shop's meter box.", Cause.ELECTRICAL_FAULT, new String[]{"E1"}, 4.932, -1.712},
    };

    public static void load(IncidentService service) throws IOException {
        IncidentRepository incidents = service.incidentRepository();
        UnitRepository units = service.unitRepository();
        Random rnd = new Random(2026);
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        // 22 finished incidents spread over the last six months.
        // Dates are generated first and sorted so incident numbers go up with time.
        java.util.List<LocalDateTime> dates = new java.util.ArrayList<>();
        for (int n = 0; n < 22; n++) {
            dates.add(now.minusDays(4 + rnd.nextInt(175)).withHour(6 + rnd.nextInt(16)).withMinute(rnd.nextInt(60)));
        }
        java.util.Collections.sort(dates);
        for (int n = 0; n < 22; n++) {
            Object[] c = CALLS[n % CALLS.length];
            LocalDateTime reported = dates.get(n);
            Incident inc = base(incidents, c, reported, n);
            LocalDateTime dispatched = reported.plusMinutes(1 + rnd.nextInt(3));
            LocalDateTime onScene = dispatched.plusMinutes(5 + rnd.nextInt(14));
            LocalDateTime controlled = onScene.plusMinutes(10 + rnd.nextInt(60));
            LocalDateTime closed = controlled.plusMinutes(15 + rnd.nextInt(90));
            String[] unitIds = (String[]) c[6];
            inc.setStatus(IncidentStatus.CLOSED);
            inc.setDispatchedAt(dispatched);
            inc.setOnSceneAt(onScene);
            inc.setControlledAt(controlled);
            inc.setClosedAt(closed);
            for (String u : unitIds) inc.addUnit(u);
            Cause cause = (Cause) c[5];
            inc.setCause(cause);
            boolean minor = cause == Cause.FALSE_ALARM;
            inc.setInjuries(minor ? 0 : rnd.nextInt(3));
            inc.setFatalities(!minor && rnd.nextInt(15) == 0 ? 1 : 0);
            inc.setDamageEstimate(minor ? 0 : (long) (rnd.nextInt(40) + 1) * 2500);
            inc.setOfficerInCharge(rnd.nextBoolean() ? "Stn. Officer K. Mensah" : "Sub-Officer A. Boateng");
            inc.setFinalReport(minor
                    ? "Crew investigated; alarm triggered by burnt toast. No fire found. System reset."
                    : "Fire contained and extinguished. Area made safe and handed over to the owner.");
            inc.log(dispatched, BY, "Units dispatched: " + String.join(", ", unitIds));
            inc.log(onScene, BY, "First units on scene. Response time " + inc.responseMinutes() + " min.");
            inc.log(controlled, BY, "Incident declared under control.");
            inc.log(closed, BY, "Incident closed. Cause: " + cause.label() + ". All units released.");
            incidents.put(inc);
        }

        // One cancelled call.
        Incident hoax = base(incidents, CALLS[6], now.minusDays(2).withHour(23), 99);
        hoax.setStatus(IncidentStatus.CANCELLED);
        hoax.setCancelReason("Caller confirmed it was a test of the building alarm.");
        hoax.setClosedAt(hoax.getReportedAt().plusMinutes(3));
        hoax.log(hoax.getClosedAt(), BY, "Incident cancelled: " + hoax.getCancelReason());
        incidents.put(hoax);

        // Two live incidents so the dashboard has something happening.
        Incident onScene = base(incidents, CALLS[0], now.minusMinutes(26), 100);
        onScene.setSeverity(Severity.HIGH);
        onScene.setPeopleTrapped(true);
        onScene.setStatus(IncidentStatus.ON_SCENE);
        onScene.setDispatchedAt(onScene.getReportedAt().plusMinutes(1));
        onScene.setOnSceneAt(onScene.getReportedAt().plusMinutes(9));
        for (String id : new String[]{"E1", "L1", "R1"}) assign(units, onScene, id, UnitStatus.ON_SCENE);
        onScene.log(onScene.getDispatchedAt(), BY, "Units dispatched: Engine 1, Ladder 1, Rescue 1");
        onScene.log(onScene.getOnSceneAt(), BY, "First units on scene. Response time 9 min.");
        onScene.log(onScene.getOnSceneAt().plusMinutes(6), BY, "One occupant rescued from first floor, handed to paramedics.");
        incidents.put(onScene);

        Incident waiting = base(incidents, CALLS[2], now.minusMinutes(4), 101);
        waiting.setSeverity(Severity.MEDIUM);
        incidents.put(waiting);

        incidents.saveAll();
        units.saveAll();
    }

    private static Incident base(IncidentRepository repo, Object[] c, LocalDateTime reported, int n) {
        Severity[] sev = Severity.values();
        Incident inc = new Incident(repo.nextId(reported.getYear()), (IncidentType) c[0], sev[(n * 7) % sev.length],
                IncidentStatus.REPORTED, (String) c[1], (String) c[2], (String) c[3],
                "Caller " + (n + 1), "0244 " + String.format("%06d", 100000 + n * 7919 % 900000),
                (String) c[4], false, reported, BY);
        inc.log(reported, BY, "Incident logged: " + inc.getType().label() + ".");
        double lat = (Double) c[7], lon = (Double) c[8];
        inc.setCoordinates(lat, lon);
        Station st = GhanaStations.nearest(lat, lon);
        inc.setRegion(st.region());
        inc.setStation(st.name());
        inc.log(reported, BY, String.format(java.util.Locale.ENGLISH, "Alert routed to %s (%s), about %.1f km from the pin.",
                st.name(), st.region().fullName(), GhanaStations.distanceKm(st, lat, lon)));
        repo.put(inc); // reserve the number before the next one is generated
        return inc;
    }

    private static void assign(UnitRepository units, Incident inc, String unitId, UnitStatus status) {
        Unit u = units.findById(unitId).orElse(null);
        if (u == null) return;
        u.setStatus(status);
        u.setCurrentIncidentId(inc.getId());
        inc.addUnit(unitId);
    }
}
