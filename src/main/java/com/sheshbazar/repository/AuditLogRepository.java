package com.sheshbazar.repository;

import com.sheshbazar.model.AuditEntry;

import java.time.Instant;
import java.util.List;

public interface AuditLogRepository {

    void insert(long actorId, String action, String targetType, long targetId, String reason, Instant at);

    List<AuditEntry> findRecent(int limit);

    List<AuditEntry> findByTarget(String targetType, long targetId);
}
