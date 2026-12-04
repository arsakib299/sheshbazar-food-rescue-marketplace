package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Abstraction + Inheritance: common account data and login-lock behaviour shared by
 * {@link Customer}, {@link Seller} and {@link Admin}.
 */
public abstract class User {
    private long id;
    private String fullName;
    private String email;
    private String mobile;
    private String passwordHash;
    private boolean mobileVerified;
    private boolean emailVerified;
    private boolean active = true;
    private int failedLogins;
    private Instant lockedUntil;
    private Instant createdAt;

    /** Polymorphism: each role reports its own role constant. */
    public abstract Role getRole();

    /** Polymorphism: each role has its own landing page after login. */
    public abstract String getHomePath();

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** Counts a failed login and locks the account for {@code lockFor} once {@code maxAttempts} is reached. */
    public void registerFailedLogin(Instant now, int maxAttempts, Duration lockFor) {
        failedLogins++;
        if (failedLogins >= maxAttempts) {
            lockedUntil = now.plus(lockFor);
            failedLogins = 0;
        }
    }

    public void registerSuccessfulLogin() {
        failedLogins = 0;
        lockedUntil = null;
    }

    public String getFirstName() {
        if (fullName == null) {
            return "";
        }
        int space = fullName.indexOf(' ');
        return space > 0 ? fullName.substring(0, space) : fullName;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isMobileVerified() {
        return mobileVerified;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public void setMobileVerified(boolean mobileVerified) {
        this.mobileVerified = mobileVerified;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getFailedLogins() {
        return failedLogins;
    }

    public void setFailedLogins(int failedLogins) {
        this.failedLogins = failedLogins;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return getRole() + "#" + id + "(" + email + ")";
    }
}
