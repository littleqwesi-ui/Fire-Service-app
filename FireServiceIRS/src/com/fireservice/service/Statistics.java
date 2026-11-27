package com.fireservice.service;

import com.fireservice.model.Cause;
import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.IncidentType;
import com.fireservice.model.Severity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Figures for the Statistics screen and the dashboard, worked out from a list of incidents. */
public class Statistics {
    public final int total;
    public final int closed;
    public final int cancelled;
    public final int active;
    public final double averageResponseMinutes; // -1 when there is nothing to average
    public final int injuries;
    public final int fatalities;
    public final long damage;
    public final Map<IncidentType, Integer> byType = new EnumMap<>(IncidentType.class);
    public final Map<Cause, Integer> byCause = new EnumMap<>(Cause.class);
    public final Map<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
    public final Map<String, Integer> byMonth = new LinkedHashMap<>();
    public final Map<String, Integer> byRegion = new LinkedHashMap<>();

    /**
     * @param since only incidents reported on/after this time are counted (null = all time)
     * @param months how many recent months to show in {@link #byMonth}
     */
    public Statistics(List<Incident> incidents, LocalDateTime since, int months) {
        int t = 0, c = 0, x = 0, a = 0, inj = 0, fat = 0, responses = 0;
        long dmg = 0, responseTotal = 0;
        for (IncidentType type : IncidentType.values()) byType.put(type, 0);
        for (Severity s : Severity.values()) bySeverity.put(s, 0);

        YearMonth current = YearMonth.from(LocalDate.now());
        for (int m = months - 1; m >= 0; m--) {
            YearMonth ym = current.minusMonths(m);
            byMonth.put(label(ym), 0);
        }

        for (Incident i : incidents) {
            YearMonth ym = YearMonth.from(i.getReportedAt());
            byMonth.computeIfPresent(label(ym), (k, v) -> v + 1);
            if (since != null && i.getReportedAt().isBefore(since)) continue;

            t++;
            if (i.getStatus() == IncidentStatus.CLOSED) c++;
            else if (i.getStatus() == IncidentStatus.CANCELLED) x++;
            else a++;
            byType.merge(i.getType(), 1, Integer::sum);
            if (i.getRegion() != null) byRegion.merge(i.getRegion().label(), 1, Integer::sum);
            bySeverity.merge(i.getSeverity(), 1, Integer::sum);
            if (i.getCause() != null) byCause.merge(i.getCause(), 1, Integer::sum);
            inj += i.getInjuries();
            fat += i.getFatalities();
            dmg += i.getDamageEstimate();
            long r = i.responseMinutes();
            if (r >= 0) {
                responseTotal += r;
                responses++;
            }
        }
        total = t;
        closed = c;
        cancelled = x;
        active = a;
        injuries = inj;
        fatalities = fat;
        damage = dmg;
        averageResponseMinutes = responses == 0 ? -1 : (double) responseTotal / responses;
    }

    private static String label(YearMonth ym) {
        return ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + (ym.getYear() % 100);
    }

    public static String formatMinutes(double minutes) {
        return minutes < 0 ? "-" : String.format(Locale.ENGLISH, "%.1f min", minutes);
    }
}
