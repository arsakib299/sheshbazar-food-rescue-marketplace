package com.sheshbazar.model;

/** A partner organisation that collects unsold food. It has no account: it answers from links in its e-mails. */
public record Ngo(long id, String name, NgoKind kind, String about, String address, String contact, String email, String mobile, long zoneId, String zoneName,
                  GeoPoint location, String lang, boolean active, boolean demo) {

    /** For trying the feature: only demo shops see demo partners, and they are marked as such. */
    public boolean isDemo() {
        return demo;
    }

    /** A *.test address can never receive mail. */
    public boolean isReachable() {
        return !isDemoAddress(email);
    }

    public static boolean isDemoAddress(String email) {
        return email != null && email.endsWith(".test");
    }

    /** The id as text, to compare with a submitted form value. */
    public String getKey() {
        return String.valueOf(id);
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public NgoKind getKind() {
        return kind;
    }

    /** Who they help, in one sentence. */
    public String getAbout() {
        return about;
    }

    public String getAddress() {
        return address;
    }

    public String getContact() {
        return contact;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public long getZoneId() {
        return zoneId;
    }

    public String getZoneName() {
        return zoneName;
    }

    public String getLang() {
        return lang;
    }

    public boolean isActive() {
        return active;
    }
}
