package com.sheshbazar.service;

import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;
import com.sheshbazar.repository.AlertLogRepository;
import com.sheshbazar.service.event.ExpiryEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Raises seller expiry alerts exactly once per (batch, threshold). Uniqueness is enforced by the
 * alert_log unique key, so concurrent scans cannot duplicate an alert.
 */
public class AlertService {
    private final AlertLogRepository alertLog;
    private final ExpiryEventPublisher publisher;

    public AlertService(AlertLogRepository alertLog, ExpiryEventPublisher publisher) {
        this.alertLog = alertLog;
        this.publisher = publisher;
    }

    /**
     * Records every enabled threshold the batch has crossed and notifies only for the tightest one,
     * so a batch added with 5 hours left produces a single "6 hours" alert, not four.
     *
     * @return the threshold that was announced by this call, if any
     */
    public Optional<AlertThreshold> raiseAlerts(Batch batch, long sellerId, Set<AlertThreshold> enabled, Instant now) {
        Duration remaining = batch.remainingAt(now);
        List<AlertThreshold> crossed = enabled.stream()
                .filter(t -> t.isCrossed(remaining))
                .sorted(Comparator.comparingInt(AlertThreshold::getHours))
                .toList();
        if (crossed.isEmpty()) {
            return Optional.empty();
        }
        AlertThreshold tightest = crossed.get(0);
        boolean tightestIsNew = false;
        for (AlertThreshold t : crossed) {
            boolean inserted = alertLog.insertIfAbsent(batch.getId(), t.getHours(), now);
            if (t == tightest) {
                tightestIsNew = inserted;
            }
        }
        if (tightestIsNew) {
            publisher.thresholdCrossed(batch, sellerId, tightest);
            return Optional.of(tightest);
        }
        return Optional.empty();
    }
}
