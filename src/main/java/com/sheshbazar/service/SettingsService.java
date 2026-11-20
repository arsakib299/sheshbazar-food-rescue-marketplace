package com.sheshbazar.service;

import com.sheshbazar.repository.SettingsRepository;

import java.time.Duration;

/** Typed access to admin-configurable platform settings stored in the settings table. */
public class SettingsService {
    public static final String CLOCK_OFFSET = "clock.offset.seconds";
    public static final String STOP_SELLING_BUFFER = "stop_selling_buffer_minutes";
    public static final String NO_SHOW_LIMIT = "no_show_limit";
    public static final String REPORT_THRESHOLD = "report_pause_threshold";
    public static final String HOLD_MINUTES = "hold_minutes";

    private final SettingsRepository repository;

    public SettingsService(SettingsRepository repository) {
        this.repository = repository;
    }

    private long number(String key, long fallback) {
        return repository.get(key).map(v -> {
            try {
                return Long.parseLong(v.trim());
            } catch (NumberFormatException e) {
                return fallback;
            }
        }).orElse(fallback);
    }

    public Duration stopSellingBuffer() {
        return Duration.ofMinutes(number(STOP_SELLING_BUFFER, 30));
    }

    public Duration holdDuration() {
        return Duration.ofMinutes(number(HOLD_MINUTES, 15));
    }

    public int noShowLimit() {
        return (int) number(NO_SHOW_LIMIT, 3);
    }

    public int reportThreshold() {
        return (int) number(REPORT_THRESHOLD, 3);
    }

    public Duration clockOffset() {
        return Duration.ofSeconds(number(CLOCK_OFFSET, 0));
    }

    public void saveClockOffset(Duration offset) {
        repository.put(CLOCK_OFFSET, String.valueOf(offset.getSeconds()));
    }

    public void saveStopSellingBuffer(int minutes) {
        repository.put(STOP_SELLING_BUFFER, String.valueOf(minutes));
    }
}
