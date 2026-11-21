package com.sheshbazar.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** A named pickup area (campus gate, market, neighbourhood) used as the main location path. */
public class Zone {
    private long id;
    private String name;
    private String nameBn;
    private ZoneType type;
    private String district;
    private String locality;
    private GeoPoint center;
    private boolean popular;

    public Zone() {
    }

    public Zone(long id, String name, String nameBn, ZoneType type, String district, String locality,
                GeoPoint center, boolean popular) {
        this.id = id;
        this.name = name;
        this.nameBn = nameBn;
        this.type = type;
        this.district = district;
        this.locality = locality;
        this.center = center;
        this.popular = popular;
    }

    /** Returns the Bangla name when the UI language is Bangla. */
    public String displayName(String lang) {
        return "bn".equals(lang) && nameBn != null ? nameBn : name;
    }

    /** Initials of the English name, e.g. "DIU" for "Daffodil International University". */
    public String getAcronym() {
        return Arrays.stream(name.split("[\\s\\-]+"))
                .filter(w -> !w.isEmpty() && Character.isUpperCase(w.charAt(0)))
                .map(w -> w.substring(0, 1))
                .collect(Collectors.joining());
    }

    /** Case-insensitive match on English or Bangla name, locality or acronym (used by the location search). */
    public boolean matches(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return false;
        }
        return name.toLowerCase(Locale.ROOT).contains(q)
                || (nameBn != null && nameBn.contains(query.trim()))
                || (locality != null && locality.toLowerCase(Locale.ROOT).contains(q))
                || (q.length() >= 2 && getAcronym().toLowerCase(Locale.ROOT).equals(q));
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNameBn() {
        return nameBn;
    }

    public ZoneType getType() {
        return type;
    }

    public String getDistrict() {
        return district;
    }

    public String getLocality() {
        return locality;
    }

    public GeoPoint getCenter() {
        return center;
    }

    public boolean isPopular() {
        return popular;
    }
}
