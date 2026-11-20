package com.sheshbazar.model;

/** Inheritance: a buyer who reserves and picks up rescued food. */
public class Customer extends User {
    private int noShowCount;
    private boolean codAllowed = true;

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }

    @Override
    public String getHomePath() {
        return "/home";
    }

    public void recordNoShow() {
        noShowCount++;
    }

    public void revokeCashOnPickup() {
        codAllowed = false;
    }

    /** Admin reset after a no-show suspension. */
    public void resetNoShows() {
        noShowCount = 0;
        codAllowed = true;
    }

    public boolean canUseCashOnPickup() {
        return codAllowed;
    }

    public int getNoShowCount() {
        return noShowCount;
    }

    public void setNoShowCount(int noShowCount) {
        this.noShowCount = noShowCount;
    }

    public boolean isCodAllowed() {
        return codAllowed;
    }

    public void setCodAllowed(boolean codAllowed) {
        this.codAllowed = codAllowed;
    }
}
