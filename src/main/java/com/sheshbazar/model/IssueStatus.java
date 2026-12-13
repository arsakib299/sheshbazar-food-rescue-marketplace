package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: a problem with a collected order, from the customer's report to a solution or the admin's decision. */
public enum IssueStatus implements StatusState<IssueStatus> {
    /** Waiting for the shop's answer. */
    OPEN,
    /** The shop answered; waiting for the customer to say whether that solves it. */
    ANSWERED,
    /** Not solved between them: the admin decides. */
    ESCALATED,
    /** Solved. Never counts against the shop. */
    RESOLVED,
    /** The admin decided for the customer. Lowers the shop's trust score. */
    UPHELD,
    /** The admin decided for the shop. */
    DISMISSED;

    @Override
    public Set<IssueStatus> allowedNext() {
        return switch (this) {
            case OPEN -> EnumSet.of(ANSWERED, ESCALATED, RESOLVED);
            case ANSWERED -> EnumSet.of(RESOLVED, ESCALATED);
            case ESCALATED -> EnumSet.of(UPHELD, DISMISSED, RESOLVED);
            case RESOLVED, UPHELD, DISMISSED -> EnumSet.noneOf(IssueStatus.class);
        };
    }

    public boolean isOpen() {
        return this == OPEN || this == ANSWERED || this == ESCALATED;
    }
}
