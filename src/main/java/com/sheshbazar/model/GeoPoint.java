package com.sheshbazar.model;

import java.io.Serializable;

/** Immutable value object: a latitude/longitude pair with Haversine distance and bounding-box helpers. */
public final class GeoPoint implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final double lat;
    private final double lon;

    public GeoPoint(double lat, double lon) {
        if (Double.isNaN(lat) || lat < -90 || lat > 90) {
            throw new IllegalArgumentException("Latitude out of range: " + lat);
        }
        if (Double.isNaN(lon) || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Longitude out of range: " + lon);
        }
        this.lat = lat;
        this.lon = lon;
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }

    /** Great-circle distance using the Haversine formula. */
    public double distanceKm(GeoPoint other) {
        double dLat = Math.toRadians(other.lat - lat);
        double dLon = Math.toRadians(other.lon - lon);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Cheap rectangular pre-filter that fully contains the circle of the given radius. */
    public BoundingBox boundingBox(double radiusKm) {
        if (radiusKm <= 0) {
            throw new IllegalArgumentException("Radius must be positive");
        }
        double dLat = Math.toDegrees(radiusKm / EARTH_RADIUS_KM);
        double cosLat = Math.max(Math.cos(Math.toRadians(lat)), 1e-6);
        double dLon = Math.toDegrees(radiusKm / (EARTH_RADIUS_KM * cosLat));
        return new BoundingBox(lat - dLat, lat + dLat, lon - dLon, lon + dLon);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GeoPoint g && Double.compare(lat, g.lat) == 0 && Double.compare(lon, g.lon) == 0;
    }

    @Override
    public int hashCode() {
        return 31 * Double.hashCode(lat) + Double.hashCode(lon);
    }

    @Override
    public String toString() {
        return String.format(java.util.Locale.ROOT, "%.6f,%.6f", lat, lon);
    }

    /** Immutable record holding the rectangle used by the SQL pre-filter. */
    public record BoundingBox(double minLat, double maxLat, double minLon, double maxLon) {
        public boolean contains(GeoPoint p) {
            return p.getLat() >= minLat && p.getLat() <= maxLat && p.getLon() >= minLon && p.getLon() <= maxLon;
        }
    }
}
