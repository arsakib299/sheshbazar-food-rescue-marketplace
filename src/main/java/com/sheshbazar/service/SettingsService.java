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
    public static final String COMMISSION_PERCENT = "commission_percent";
    /** Default platform commission: below food-delivery apps (20-25%), since there is no delivery to pay for. */
    public static final java.math.BigDecimal DEFAULT_COMMISSION = new java.math.BigDecimal("10");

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

    /** Platform commission in percent (0-30), taken from the seller's share of each completed order. */
    public java.math.BigDecimal commissionPercent() {
        return repository.get(COMMISSION_PERCENT).map(v -> {
            try {
                java.math.BigDecimal p = new java.math.BigDecimal(v.trim());
                return p.signum() < 0 || p.compareTo(com.sheshbazar.model.CommissionPolicy.MAX_PERCENT) > 0
                        ? DEFAULT_COMMISSION : p;
            } catch (NumberFormatException e) {
                return DEFAULT_COMMISSION;
            }
        }).orElse(DEFAULT_COMMISSION);
    }

    public void saveCommissionPercent(java.math.BigDecimal percent) {
        repository.put(COMMISSION_PERCENT, percent.toPlainString());
    }

    public void saveStopSellingBuffer(int minutes) {
        repository.put(STOP_SELLING_BUFFER, String.valueOf(minutes));
    }
}
