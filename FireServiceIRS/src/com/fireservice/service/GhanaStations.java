package com.fireservice.service;

import com.fireservice.model.GhanaRegion;
import com.fireservice.model.Station;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The list of fire stations shown on the map and used to route incidents.
 *
 * HOW TO EDIT: every station is one line in {@link #ALL}: name, region, latitude, longitude.
 * The positions below are the TOWN centres, not surveyed station gates, and the list is a starter set,
 * not the official register. Replace them with the real station positions from the Fire Service.
 */
public final class GhanaStations {
    private GhanaStations() {}

    private static Station s(String town, GhanaRegion region, double lat, double lon) {
        return new Station(town + " Fire Station", region, lat, lon);
    }

    public static final List<Station> ALL = List.of(
            // Greater Accra
            s("Accra Central", GhanaRegion.GREATER_ACCRA, 5.548, -0.205),
            s("Kaneshie", GhanaRegion.GREATER_ACCRA, 5.570, -0.236),
            s("Madina", GhanaRegion.GREATER_ACCRA, 5.668, -0.165),
            s("Tema", GhanaRegion.GREATER_ACCRA, 5.667, -0.017),
            s("Dodowa", GhanaRegion.GREATER_ACCRA, 5.884, 0.098),
            // Ashanti
            s("Kumasi Central", GhanaRegion.ASHANTI, 6.692, -1.620),
            s("Asokwa", GhanaRegion.ASHANTI, 6.658, -1.598),
            s("Obuasi", GhanaRegion.ASHANTI, 6.206, -1.668),
            s("Ejisu", GhanaRegion.ASHANTI, 6.727, -1.469),
            s("Mampong", GhanaRegion.ASHANTI, 7.063, -1.401),
            // Western
            s("Takoradi", GhanaRegion.WESTERN, 4.897, -1.760),
            s("Sekondi", GhanaRegion.WESTERN, 4.934, -1.704),
            s("Tarkwa", GhanaRegion.WESTERN, 5.304, -1.994),
            s("Axim", GhanaRegion.WESTERN, 4.867, -2.240),
            s("Half Assini", GhanaRegion.WESTERN, 5.054, -2.883),
            // Western North
            s("Sefwi Wiawso", GhanaRegion.WESTERN_NORTH, 6.203, -2.486),
            s("Bibiani", GhanaRegion.WESTERN_NORTH, 6.463, -2.329),
            s("Enchi", GhanaRegion.WESTERN_NORTH, 5.820, -2.820),
            // Central
            s("Cape Coast", GhanaRegion.CENTRAL, 5.106, -1.247),
            s("Kasoa", GhanaRegion.CENTRAL, 5.534, -0.418),
            s("Winneba", GhanaRegion.CENTRAL, 5.351, -0.627),
            s("Mankessim", GhanaRegion.CENTRAL, 5.267, -1.017),
            s("Dunkwa-on-Offin", GhanaRegion.CENTRAL, 5.960, -1.780),
            // Eastern
            s("Koforidua", GhanaRegion.EASTERN, 6.094, -0.259),
            s("Nkawkaw", GhanaRegion.EASTERN, 6.550, -0.770),
            s("Akim Oda", GhanaRegion.EASTERN, 5.930, -0.990),
            s("Nsawam", GhanaRegion.EASTERN, 5.810, -0.350),
            // Volta
            s("Ho", GhanaRegion.VOLTA, 6.601, 0.471),
            s("Hohoe", GhanaRegion.VOLTA, 7.150, 0.470),
            s("Keta", GhanaRegion.VOLTA, 5.918, 0.987),
            s("Aflao", GhanaRegion.VOLTA, 6.117, 1.190),
            s("Sogakope", GhanaRegion.VOLTA, 6.000, 0.600),
            // Oti
            s("Dambai", GhanaRegion.OTI, 8.067, 0.183),
            s("Jasikan", GhanaRegion.OTI, 7.400, 0.470),
            s("Nkwanta", GhanaRegion.OTI, 8.270, 0.510),
            // Northern
            s("Tamale", GhanaRegion.NORTHERN, 9.407, -0.853),
            s("Yendi", GhanaRegion.NORTHERN, 9.430, -0.010),
            // Savannah
            s("Damongo", GhanaRegion.SAVANNAH, 9.083, -1.817),
            s("Bole", GhanaRegion.SAVANNAH, 9.030, -2.480),
            s("Salaga", GhanaRegion.SAVANNAH, 8.550, -0.520),
            // North East
            s("Nalerigu", GhanaRegion.NORTH_EAST, 10.527, -0.367),
            s("Walewale", GhanaRegion.NORTH_EAST, 10.350, -0.800),
            // Upper East
            s("Bolgatanga", GhanaRegion.UPPER_EAST, 10.786, -0.851),
            s("Navrongo", GhanaRegion.UPPER_EAST, 10.890, -1.090),
            s("Bawku", GhanaRegion.UPPER_EAST, 11.060, -0.240),
            // Upper West
            s("Wa", GhanaRegion.UPPER_WEST, 10.060, -2.510),
            s("Tumu", GhanaRegion.UPPER_WEST, 10.880, -1.980),
            s("Lawra", GhanaRegion.UPPER_WEST, 10.650, -2.900),
            // Bono
            s("Sunyani", GhanaRegion.BONO, 7.340, -2.327),
            s("Berekum", GhanaRegion.BONO, 7.450, -2.580),
            s("Dormaa Ahenkro", GhanaRegion.BONO, 7.280, -2.880),
            // Bono East
            s("Techiman", GhanaRegion.BONO_EAST, 7.583, -1.933),
            s("Kintampo", GhanaRegion.BONO_EAST, 8.057, -1.730),
            s("Atebubu", GhanaRegion.BONO_EAST, 7.750, -0.980),
            // Ahafo
            s("Goaso", GhanaRegion.AHAFO, 6.800, -2.520),
            s("Bechem", GhanaRegion.AHAFO, 7.080, -2.020));

    /** Straight-line distance in kilometres between two points. */
    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    public static double distanceKm(Station st, double lat, double lon) {
        return distanceKm(lat, lon, st.latitude(), st.longitude());
    }

    /** The station closest to a point (as the crow flies). */
    public static Station nearest(double lat, double lon) {
        Station best = null;
        double bestKm = Double.MAX_VALUE;
        for (Station st : ALL) {
            double km = distanceKm(st, lat, lon);
            if (km < bestKm) {
                bestKm = km;
                best = st;
            }
        }
        return best;
    }

    public static List<Station> inRegion(GhanaRegion region) {
        List<Station> out = new ArrayList<>();
        for (Station st : ALL) if (st.region() == region) out.add(st);
        return out;
    }

    /** The station named {@code name}, ignoring case, or null. */
    public static Station byName(String name) {
        if (name == null) return null;
        String n = name.trim().toLowerCase(Locale.ROOT);
        for (Station st : ALL) if (st.name().toLowerCase(Locale.ROOT).equals(n)) return st;
        return null;
    }
}
