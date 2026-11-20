package com.sheshbazar.model;

/** A named pickup area (campus gate, market, neighbourhood) used as the main location path. */
public class Zone {
    private long id;
    private String name;
    private String nameBn;
    private ZoneType type;
    private String district;
    private GeoPoint center;

    public Zone() {
    }

    public Zone(long id, String name, String nameBn, ZoneType type, String district, GeoPoint center) {
        this.id = id;
        this.name = name;
        this.nameBn = nameBn;
        this.type = type;
        this.district = district;
        this.center = center;
    }

    /** Returns the Bangla name when the UI language is Bangla. */
    public String displayName(String lang) {
        return "bn".equals(lang) && nameBn != null ? nameBn : name;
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

    public GeoPoint getCenter() {
        return center;
    }
}
