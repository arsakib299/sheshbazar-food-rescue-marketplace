package com.sheshbazar.model;

import java.time.Duration;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Seller-selectable expiry alert thresholds. */
public enum AlertThreshold {
    H72(72), H24(24), H12(12), H6(6);

    private final int hours;

    AlertThreshold(int hours) {
        this.hours = hours;
    }

    public int getHours() {
        return hours;
    }

    public Duration asDuration() {
        return Duration.ofHours(hours);
    }

    /** True once the remaining time has dropped to or below this threshold. */
    public boolean isCrossed(Duration remaining) {
        return remaining.compareTo(asDuration()) <= 0;
    }

    public static Optional<AlertThreshold> ofHours(int hours) {
        return Arrays.stream(values()).filter(t -> t.hours == hours).findFirst();
    }

    /** Parses "72,24,12,6" into a Set; unknown values are ignored. */
    public static Set<AlertThreshold> parse(String csv) {
        Set<AlertThreshold> set = EnumSet.noneOf(AlertThreshold.class);
        if (csv == null || csv.isBlank()) {
            return set;
        }
        for (String part : csv.split(",")) {
            try {
                ofHours(Integer.parseInt(part.trim())).ifPresent(set::add);
            } catch (NumberFormatException ignored) {
                // skip malformed entry
            }
        }
        return set;
    }

    public static String toCsv(Set<AlertThreshold> thresholds) {
        return thresholds.stream().map(t -> String.valueOf(t.hours)).collect(Collectors.joining(","));
    }
}
