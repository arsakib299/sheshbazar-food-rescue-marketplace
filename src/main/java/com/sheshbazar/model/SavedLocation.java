package com.sheshbazar.model;

/** A customer's named location (Home, University, Office) pointing at a zone. */
public record SavedLocation(long id, long customerId, LocationLabel label, Zone zone) {

    public long getId() {
        return id;
    }

    public LocationLabel getLabel() {
        return label;
    }

    public Zone getZone() {
        return zone;
    }
}
