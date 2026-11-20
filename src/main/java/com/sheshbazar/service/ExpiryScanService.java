package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.service.event.ExpiryEventPublisher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Periodic expiry scan (run by the scheduler thread): expires batches whose time is up, publishes
 * Observer events, raises threshold alerts and closes listings whose selling or pickup window ended.
 */
public class ExpiryScanService {
    private static final Logger LOG = Logger.getLogger(ExpiryScanService.class.getName());
    private static final Duration HORIZON = Duration.ofHours(72);

    private final BatchRepository batches;
    private final ListingRepository listings;
    private final AlertService alerts;
    private final ExpiryEventPublisher publisher;
    private final TransactionManager tx;
    private final Clock clock;

    public ExpiryScanService(BatchRepository batches, ListingRepository listings, AlertService alerts,
                             ExpiryEventPublisher publisher, TransactionManager tx, Clock clock) {
        this.batches = batches;
        this.listings = listings;
        this.alerts = alerts;
        this.publisher = publisher;
        this.tx = tx;
        this.clock = clock;
    }

    /** One full scan; safe to run repeatedly. Returns the number of batches expired. */
    public int scan() {
        Instant now = clock.instant();
        int expired = 0;
        for (BatchRepository.ScanCandidate c : batches.findScanCandidates(now.plus(HORIZON))) {
            Batch batch = c.batch();
            try {
                if (batch.isExpiredAt(now)) {
                    tx.run(() -> {
                        batch.changeStatus(BatchStatus.EXPIRED);
                        batches.updateStatus(batch.getId(), BatchStatus.EXPIRED);
                        // Observer pattern: listing hider and seller notifier react.
                        publisher.expired(batch, c.sellerId());
                    });
                    expired++;
                } else {
                    tx.run(() -> alerts.raiseAlerts(batch, c.sellerId(), AlertThreshold.parse(c.thresholdsCsv()), now));
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Expiry scan failed for batch " + batch.getId(), e);
            }
        }
        listings.expireEnded(now);
        return expired;
    }
}
