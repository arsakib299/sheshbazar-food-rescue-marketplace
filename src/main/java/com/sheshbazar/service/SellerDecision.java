package com.sheshbazar.service;

import com.sheshbazar.model.SellerStatus;

/** Admin decisions on a seller, each mapped to the target state (or none for "request info"). */
public enum SellerDecision {
    APPROVE(SellerStatus.VERIFIED, false),
    REJECT(SellerStatus.REJECTED, true),
    REQUEST_INFO(null, true),
    SUSPEND(SellerStatus.SUSPENDED, true),
    REINSTATE(SellerStatus.VERIFIED, false);

    private final SellerStatus target;
    private final boolean reasonRequired;

    SellerDecision(SellerStatus target, boolean reasonRequired) {
        this.target = target;
        this.reasonRequired = reasonRequired;
    }

    public SellerStatus getTarget() {
        return target;
    }

    public boolean isReasonRequired() {
        return reasonRequired;
    }

    public String auditAction() {
        return "SELLER_" + name();
    }
}
