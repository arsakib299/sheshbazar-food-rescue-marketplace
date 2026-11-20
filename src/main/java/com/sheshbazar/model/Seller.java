package com.sheshbazar.model;

import com.sheshbazar.exception.SellerNotVerifiedException;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/** Inheritance: a shop owner. Verification status follows the State pattern via {@link SellerStatus}. */
public class Seller extends User {
    private SellerStatus status = SellerStatus.PENDING;
    private String adminNote;
    private Instant statusChangedAt;
    private EnumSet<AlertThreshold> alertThresholds = EnumSet.allOf(AlertThreshold.class);
    private Shop shop;

    @Override
    public Role getRole() {
        return Role.SELLER;
    }

    @Override
    public String getHomePath() {
        return "/seller/dashboard";
    }

    /** State pattern: delegate the legality check to the current state. */
    public void changeStatus(SellerStatus next, String note, Instant now) {
        this.status = status.transitionTo(next);
        this.adminNote = note;
        this.statusChangedAt = now;
    }

    public boolean canPublish() {
        return status == SellerStatus.VERIFIED && isActive();
    }

    public void requireVerified() {
        if (!canPublish()) {
            throw new SellerNotVerifiedException();
        }
    }

    public SellerStatus getStatus() {
        return status;
    }

    public void setStatus(SellerStatus status) {
        this.status = status;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = adminNote;
    }

    public Instant getStatusChangedAt() {
        return statusChangedAt;
    }

    public void setStatusChangedAt(Instant statusChangedAt) {
        this.statusChangedAt = statusChangedAt;
    }

    public Set<AlertThreshold> getAlertThresholds() {
        return EnumSet.copyOf(alertThresholds);
    }

    public void setAlertThresholds(Set<AlertThreshold> thresholds) {
        EnumSet<AlertThreshold> copy = EnumSet.noneOf(AlertThreshold.class);
        copy.addAll(thresholds);
        this.alertThresholds = copy;
    }

    public boolean hasThreshold(String name) {
        return alertThresholds.stream().anyMatch(t -> t.name().equals(name));
    }

    public Shop getShop() {
        return shop;
    }

    public void setShop(Shop shop) {
        this.shop = shop;
    }
}
