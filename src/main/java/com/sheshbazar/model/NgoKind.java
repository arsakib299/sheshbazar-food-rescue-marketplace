package com.sheshbazar.model;

/** What kind of partner organisation receives a donation, so the seller knows who is helped. */
public enum NgoKind {
    NGO("bi-people"), ORPHANAGE("bi-house-heart"), KITCHEN("bi-cup-hot"), SHELTER("bi-house"), RELIGIOUS("bi-building");

    private final String icon;

    NgoKind(String icon) {
        this.icon = icon;
    }

    public String getIcon() {
        return icon;
    }
}
