package com.fireservice.model;

/** A fire station that can be told about an incident. Coordinates are the position on the map. */
public final class Station {
    private final String name;
    private final GhanaRegion region;
    private final double latitude, longitude;

    public Station(String name, GhanaRegion region, double latitude, double longitude) {
        this.name = name;
        this.region = region;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String name() { return name; }
    public GhanaRegion region() { return region; }
    public double latitude() { return latitude; }
    public double longitude() { return longitude; }

    /** Short name for map labels: "Takoradi Fire Station" becomes "Takoradi". */
    public String town() { return name.replace(" Fire Station", ""); }

    @Override
    public String toString() { return name; }
}
