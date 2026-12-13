package com.sheshbazar.model;

import java.util.List;

/** Tabs of the notification centre. Category filters match on the stored message key. */
public enum NotificationFilter {
    ALL(List.of()),
    UNREAD(List.of()),
    EXPIRY(List.of("notify.batchExpiring", "notify.batchExpired", "notify.listingAutoPaused")),
    ORDERS(List.of("notify.newOrder", "notify.orderConfirmed", "notify.orderCancelled", "notify.holdExpired",
            "notify.pickupDone", "notify.noShow", "notify.pickupReminder", "notify.reviewPrompt",
            "notify.donationAccepted", "notify.donationDeclined", "notify.donationNext",
            "notify.issueNew", "notify.issueAnswered", "notify.issueSolved", "notify.issueEscalated", "notify.issueNoAnswer", "notify.issueDecided", "notify.donationExpired", "notify.donationMissed")),
    ACCOUNT(List.of("notify.passwordChanged", "notify.profileUpdated", "notify.otp", "notify.codRevoked",
            "notify.codRestored"));

    private final List<String> messageKeys;

    NotificationFilter(List<String> messageKeys) {
        this.messageKeys = messageKeys;
    }

    public List<String> getMessageKeys() {
        return messageKeys;
    }

    /** Tabs worth showing to each role (admins get no order or expiry messages). */
    public static List<NotificationFilter> forRole(Role role) {
        return switch (role) {
            case SELLER -> List.of(values());
            case CUSTOMER -> List.of(ALL, UNREAD, ORDERS, ACCOUNT);
            case ADMIN -> List.of(ALL, UNREAD);
        };
    }

    public static NotificationFilter parse(String value) {
        if (value != null) {
            for (NotificationFilter f : values()) {
                if (f.name().equalsIgnoreCase(value.trim())) {
                    return f;
                }
            }
        }
        return ALL;
    }
}
