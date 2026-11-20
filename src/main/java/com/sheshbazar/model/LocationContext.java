package com.sheshbazar.model;

import java.io.Serializable;

/** The customer's current browsing location, kept in the session (zone, GPS or a saved place). */
public record LocationContext(Long zoneId, String zoneName, String zoneNameBn, GeoPoint point, Source source)
        implements Serializable {

    public enum Source { ZONE, GPS, SAVED }

    public static LocationContext ofZone(Zone zone, Source source) {
        return new LocationContext(zone.getId(), zone.getName(), zone.getNameBn(), zone.getCenter(), source);
    }

    public String displayName(String lang) {
        return "bn".equals(lang) && zoneNameBn != null ? zoneNameBn : zoneName;
    }

    public Long getZoneId() {
        return zoneId;
    }

    public GeoPoint getPoint() {
        return point;
    }

    public Source getSource() {
        return source;
    }

    public boolean isGps() {
        return source == Source.GPS;
    }
}
