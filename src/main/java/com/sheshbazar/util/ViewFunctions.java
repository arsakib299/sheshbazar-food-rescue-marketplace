package com.sheshbazar.util;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Static functions exposed to JSP EL through /WEB-INF/sb.tld (keeps views free of scriptlets). */
public final class ViewFunctions {

    private ViewFunctions() {
    }

    public static String dateTime(Instant instant) {
        return TimeUtil.formatDateTime(instant);
    }

    public static String fullDateTime(Instant instant) {
        return TimeUtil.formatFull(instant);
    }

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    /** A wall-clock time such as shop opening hours, e.g. "9:00 AM". */
    public static String clock(LocalTime time) {
        return time == null ? "" : CLOCK.format(time);
    }

    public static String time(Instant instant) {
        return TimeUtil.formatTime(instant);
    }

    /** Pickup window with both dates when it crosses midnight (Dhaka time). */
    public static String pickupWindow(com.sheshbazar.model.PickupWindow window) {
        return window == null ? "" : TimeUtil.formatWindow(window.getStart(), window.getEnd());
    }

    public static String inputValue(Instant instant) {
        return TimeUtil.toLocalInput(instant);
    }

    public static long epochMillis(Instant instant) {
        return instant == null ? 0 : instant.toEpochMilli();
    }

    public static String duration(Duration duration) {
        return TimeUtil.formatDuration(duration);
    }

    /** Remaining time between two instants, formatted. */
    public static String until(Instant now, Instant end) {
        if (now == null || end == null) {
            return "";
        }
        return TimeUtil.formatDuration(Duration.between(now, end));
    }

    /** Urgency tone for countdown chips: success (> 24h), warning (> 6h), danger. */
    public static String urgency(Instant now, Instant end) {
        if (now == null || end == null) {
            return "success";
        }
        long minutes = Duration.between(now, end).toMinutes();
        if (minutes > 24 * 60) {
            return "success";
        }
        return minutes > 6 * 60 ? "warning" : "danger";
    }

    public static String km(Double value) {
        if (value == null) {
            return "";
        }
        return value < 1 ? Math.round(value * 1000) + " m" : String.format(Locale.ROOT, "%.1f km", value);
    }
}
