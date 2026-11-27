package com.fireservice.model;

/** The 16 regions of Ghana, with the regional capital and the spot where the map writes the region's name. */
public enum GhanaRegion {
    GREATER_ACCRA("Greater Accra", "Accra", 5.556, -0.197, 5.85, 0.05),
    ASHANTI("Ashanti", "Kumasi", 6.689, -1.624, 6.80, -1.65),
    WESTERN("Western", "Sekondi-Takoradi", 4.885, -1.755, 5.25, -2.30),
    WESTERN_NORTH("Western North", "Sefwi Wiawso", 6.200, -2.483, 6.35, -2.70),
    CENTRAL("Central", "Cape Coast", 5.105, -1.247, 5.65, -1.20),
    EASTERN("Eastern", "Koforidua", 6.094, -0.259, 6.45, -0.45),
    VOLTA("Volta", "Ho", 6.601, 0.471, 6.80, 0.35),
    OTI("Oti", "Dambai", 8.067, 0.183, 7.85, 0.20),
    NORTHERN("Northern", "Tamale", 9.407, -0.853, 9.20, -0.85),
    SAVANNAH("Savannah", "Damongo", 9.083, -1.817, 9.10, -1.90),
    NORTH_EAST("North East", "Nalerigu", 10.527, -0.367, 10.10, -0.25),
    UPPER_EAST("Upper East", "Bolgatanga", 10.786, -0.851, 10.95, -0.90),
    UPPER_WEST("Upper West", "Wa", 10.060, -2.510, 10.30, -2.40),
    BONO("Bono", "Sunyani", 7.340, -2.327, 7.80, -2.50),
    BONO_EAST("Bono East", "Techiman", 7.583, -1.933, 7.90, -1.20),
    AHAFO("Ahafo", "Goaso", 6.800, -2.517, 7.00, -2.50);

    private final String label, capital;
    private final double capitalLat, capitalLon, labelLat, labelLon;

    GhanaRegion(String label, String capital, double capitalLat, double capitalLon, double labelLat, double labelLon) {
        this.label = label;
        this.capital = capital;
        this.capitalLat = capitalLat;
        this.capitalLon = capitalLon;
        this.labelLat = labelLat;
        this.labelLon = labelLon;
    }

    public String label() { return label; }
    public String capital() { return capital; }
    public double capitalLat() { return capitalLat; }
    public double capitalLon() { return capitalLon; }
    public double labelLat() { return labelLat; }
    public double labelLon() { return labelLon; }

    /** "Western Region" */
    public String fullName() { return label + " Region"; }

    /** Reads a saved name, returning null (not an error) for blank or unknown text. */
    public static GhanaRegion fromName(String name) {
        if (name == null || name.isBlank()) return null;
        try {
            return valueOf(name.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public String toString() { return label; }
}
