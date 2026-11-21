package com.sheshbazar.model;

import java.io.Serializable;

/** Lightweight, serializable principal kept in the HTTP session (never the password hash). */
public record SessionUser(long id, Role role, String name, boolean mobileVerified, String homePath)
        implements Serializable {

    /** Polymorphism: the landing page comes from the concrete User subclass. */
    public static SessionUser of(User user) {
        return new SessionUser(user.getId(), user.getRole(), user.getFirstName(), user.isMobileVerified(),
                user.getHomePath());
    }

    public SessionUser withMobileVerified() {
        return new SessionUser(id, role, name, true, homePath);
    }

    /** After the user edits their name or mobile number. */
    public SessionUser withProfile(String fullName, boolean verified) {
        int space = fullName.indexOf(' ');
        return new SessionUser(id, role, space > 0 ? fullName.substring(0, space) : fullName, verified, homePath);
    }

    public long getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public String getName() {
        return name;
    }

    public boolean isMobileVerified() {
        return mobileVerified;
    }

    public String getHomePath() {
        return homePath;
    }

    public boolean isCustomer() {
        return role == Role.CUSTOMER;
    }

    public boolean isSeller() {
        return role == Role.SELLER;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
