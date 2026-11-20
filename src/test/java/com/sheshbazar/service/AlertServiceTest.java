package com.sheshbazar.service;

import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;
import com.sheshbazar.repository.AlertLogRepository;
import com.sheshbazar.service.event.ExpiryEventPublisher;
import com.sheshbazar.service.event.ExpiryListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertServiceTest {
    private static final Instant NOW = Instant.parse("2026-05-10T04:00:00Z");

    /** Mirrors the UNIQUE(batch_id, threshold_hours) key with a concurrent set. */
    static final class InMemoryAlertLog implements AlertLogRepository {
        final Set<String> keys = ConcurrentHashMap.newKeySet();

        @Override
        public boolean insertIfAbsent(long batchId, int thresholdHours, Instant at) {
            return keys.add(batchId + ":" + thresholdHours);
        }
    }

    private InMemoryAlertLog log;
    private List<AlertThreshold> announced;
    private AlertService service;

    @BeforeEach
    void setUp() {
        log = new InMemoryAlertLog();
        announced = new CopyOnWriteArrayList<>();
        ExpiryEventPublisher publisher = new ExpiryEventPublisher();
        publisher.subscribe(new ExpiryListener() {
            @Override
            public void onThresholdCrossed(Batch batch, long sellerId, AlertThreshold threshold) {
                announced.add(threshold);
            }
        });
        service = new AlertService(log, publisher);
    }

    private static Batch batchExpiringIn(Duration d) {
        Batch b = new Batch(1, "B-1", 10, NOW.plus(d), NOW);
        b.setId(42);
        return b;
    }

    @Test
    void batchWithFiveHoursLeftAnnouncesOnlyTheSixHourAlertButRecordsAllCrossed() {
        Optional<AlertThreshold> result = service.raiseAlerts(batchExpiringIn(Duration.ofHours(5)), 7,
                EnumSet.allOf(AlertThreshold.class), NOW);
        assertEquals(Optional.of(AlertThreshold.H6), result);
        assertEquals(List.of(AlertThreshold.H6), announced);
        assertEquals(4, log.keys.size());
    }

    @Test
    void sameAlertIsNeverRaisedTwice() {
        Batch b = batchExpiringIn(Duration.ofHours(20));
        Set<AlertThreshold> all = EnumSet.allOf(AlertThreshold.class);
        service.raiseAlerts(b, 7, all, NOW);
        service.raiseAlerts(b, 7, all, NOW.plusSeconds(30));
        service.raiseAlerts(b, 7, all, NOW.plusSeconds(60));
        assertEquals(List.of(AlertThreshold.H24), announced);
    }

    @Test
    void laterThresholdsFireAsTimePasses() {
        Batch b = batchExpiringIn(Duration.ofHours(30));
        Set<AlertThreshold> all = EnumSet.allOf(AlertThreshold.class);
        service.raiseAlerts(b, 7, all, NOW);                              // 30h left -> 72h alert
        service.raiseAlerts(b, 7, all, NOW.plus(Duration.ofHours(7)));    // 23h left -> 24h alert
        service.raiseAlerts(b, 7, all, NOW.plus(Duration.ofHours(19)));   // 11h left -> 12h alert
        service.raiseAlerts(b, 7, all, NOW.plus(Duration.ofHours(25)));   // 5h left  -> 6h alert
        assertEquals(List.of(AlertThreshold.H72, AlertThreshold.H24, AlertThreshold.H12, AlertThreshold.H6), announced);
    }

    @Test
    void disabledThresholdsAreIgnored() {
        Optional<AlertThreshold> result = service.raiseAlerts(batchExpiringIn(Duration.ofHours(40)), 7,
                EnumSet.of(AlertThreshold.H6), NOW);
        assertTrue(result.isEmpty());
        assertTrue(log.keys.isEmpty());
    }

    @Test
    void concurrentScansProduceExactlyOneAlert() throws Exception {
        Batch b = batchExpiringIn(Duration.ofHours(10));
        Set<AlertThreshold> all = EnumSet.allOf(AlertThreshold.class);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 8; i++) {
            pool.submit(() -> {
                start.await();
                return service.raiseAlerts(b, 7, all, NOW);
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals(List.of(AlertThreshold.H12), announced);
    }
}
