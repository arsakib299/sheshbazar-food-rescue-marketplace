package com.sheshbazar.model;

import java.time.Instant;

/** Immutable record of an admin decision: who, what, when and why. */
public record AuditEntry(long id, long actorId, String actorName, String action, String targetType,
                         long targetId, String reason, Instant createdAt) {

    public long getId() {
        return id;
    }

    public String getActorName() {
        return actorName;
    }

    public String getAction() {
        return action;
    }

    public String getTargetType() {
        return targetType;
    }

    public long getTargetId() {
        return targetId;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
