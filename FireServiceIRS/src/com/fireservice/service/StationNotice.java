package com.fireservice.service;

import com.fireservice.model.Incident;
import com.fireservice.model.Station;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Builds the alert text for the responsible fire station. The program cannot send it by itself
 * (there is no SMS or email service connected): the dispatcher copies it into a call, SMS, WhatsApp or email.
 */
public final class StationNotice {
    private StationNotice() {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    public static String message(Incident i) {
        Station st = GhanaStations.byName(i.getStation());
        StringBuilder m = new StringBuilder();
        m.append("FIRE SERVICE ALERT ").append(i.getId()).append('\n');
        String to = i.getStation().isBlank() ? "Duty officer" : i.getStation();
        if (i.getRegion() != null) to += " (" + i.getRegion().fullName() + ")";
        m.append("To: ").append(to).append('\n');
        m.append("Emergency: ").append(i.getType().label()).append(" - ").append(i.getSeverity().label()).append(" severity\n");
        m.append("Reported: ").append(TIME.format(i.getReportedAt())).append('\n');
        m.append("Location: ").append(i.fullLocation()).append('\n');
        if (!i.getLandmark().isBlank()) m.append("Landmark: ").append(i.getLandmark()).append('\n');
        if (i.hasCoordinates()) {
            m.append(String.format(Locale.ENGLISH, "Map pin: %.5f, %.5f%n", i.getLatitude(), i.getLongitude()));
            m.append(String.format(Locale.ENGLISH, "Map link: https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f%n",
                    i.getLatitude(), i.getLongitude(), i.getLatitude(), i.getLongitude()));
            if (st != null) {
                m.append(String.format(Locale.ENGLISH, "Distance from station: about %.1f km (straight line)%n",
                        GhanaStations.distanceKm(st, i.getLatitude(), i.getLongitude())));
            }
        }
        m.append("People trapped or injured: ").append(i.isPeopleTrapped() ? "YES" : "No").append('\n');
        String caller = (i.getCallerName() + " " + i.getCallerPhone()).trim();
        if (!caller.isEmpty()) m.append("Caller: ").append(caller).append('\n');
        m.append("Details: ").append(i.getDescription()).append('\n');
        m.append("Please respond. National emergency numbers: Fire 192, any emergency 112.");
        return m.toString();
    }
}
