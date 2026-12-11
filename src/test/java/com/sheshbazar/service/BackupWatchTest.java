package com.sheshbazar.service;

import com.sheshbazar.repository.SettingsRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupWatchTest {
    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    private final Map<String, String> store = new HashMap<>();
    private final List<String> sent = new ArrayList<>();
    private final SettingsRepository settings = new SettingsRepository() {
        @Override
        public Optional<String> get(String key) {
            return Optional.ofNullable(store.get(key));
        }

        @Override
        public void put(String key, String value) {
            store.put(key, value);
        }
    };
    private final BackupWatch watch = new BackupWatch(settings, (title, details) -> sent.add(title + "\n" + details),
            Clock.fixed(NOW, ZoneOffset.UTC));

    private static String ago(long hours) {
        return NOW.minus(Duration.ofHours(hours)).toString();
    }

    @Test
    void staysQuietUntilTheScriptHasReported() {
        watch.check(NOW);
        assertTrue(sent.isEmpty());
    }

    @Test
    void aRecentSuccessIsFine() {
        store.put(BackupWatch.LAST_OK, ago(13));
        watch.check(NOW);
        assertTrue(sent.isEmpty());
    }

    @Test
    void aFailureAfterTheLastSuccessIsMailedOnceWithTheReason() {
        store.put(BackupWatch.LAST_OK, ago(37 - 24));
        store.put(BackupWatch.LAST_FAIL, ago(1) + "|CA certificate not found");
        watch.check(NOW);
        assertEquals(1, sent.size());
        assertTrue(sent.get(0).startsWith("The daily database backup failed"));
        assertTrue(sent.get(0).contains("Reason: CA certificate not found"));
        watch.check(NOW.plus(Duration.ofHours(2)));
        assertEquals(1, sent.size(), "not repeated within a day");
        watch.check(NOW.plus(Duration.ofHours(25)));
        assertEquals(2, sent.size(), "repeated after a day while it lasts");
    }

    @Test
    void anOldFailureFollowedBySuccessIsFine() {
        store.put(BackupWatch.LAST_FAIL, ago(30) + "|x");
        store.put(BackupWatch.LAST_OK, ago(5));
        watch.check(NOW);
        assertTrue(sent.isEmpty());
    }

    @Test
    void noSuccessFor36HoursIsMailed() {
        store.put(BackupWatch.LAST_OK, ago(40));
        watch.check(NOW);
        assertEquals(1, sent.size());
        assertTrue(sent.get(0).startsWith("No database backup for 40 hours"));
    }

    @Test
    void aNewFailureIsMailedEvenRightAfterAStaleAlert() {
        store.put(BackupWatch.LAST_OK, ago(40));
        watch.check(NOW);
        store.put(BackupWatch.LAST_FAIL, NOW.plus(Duration.ofMinutes(30)) + "|mysqldump failed");
        watch.check(NOW.plus(Duration.ofHours(1)));
        assertEquals(2, sent.size());
        assertTrue(sent.get(1).contains("mysqldump failed"));
    }

    @Test
    void checksAtMostEveryFifteenMinutes() {
        store.put(BackupWatch.LAST_OK, ago(40));
        watch.runIfDue();
        store.remove(BackupWatch.ALERTED);
        watch.runIfDue();
        assertEquals(1, sent.size());
    }
}
