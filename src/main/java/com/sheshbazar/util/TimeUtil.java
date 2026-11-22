package com.sheshbazar.util;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

/** Java Time API helpers: values are stored in UTC and shown in Asia/Dhaka. */
public final class TimeUtil {
    public static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);

    private TimeUtil() {
    }

    /** Parses an HTML datetime-local value entered in Dhaka time. */
    public static Optional<Instant> parseLocalInput(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(value.trim(), INPUT).atZone(DHAKA).toInstant());
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    public static String toLocalInput(Instant instant) {
        return instant == null ? "" : INPUT.format(instant.atZone(DHAKA).truncatedTo(ChronoUnit.MINUTES));
    }

    public static String formatDateTime(Instant instant) {
        return instant == null ? "" : DATE_TIME.format(instant.atZone(DHAKA));
    }

    public static String formatFull(Instant instant) {
        return instant == null ? "" : FULL.format(instant.atZone(DHAKA));
    }

    public static String formatTime(Instant instant) {
        return instant == null ? "" : TIME.format(instant.atZone(DHAKA));
    }

    /**
     * A pickup window in Dhaka time. The end date is repeated whenever the window ends on a different
     * calendar day than it starts (overnight windows), e.g. "21 Nov, 2:00 PM – 22 Nov, 10:30 AM".
     */
    public static String formatWindow(Instant start, Instant end) {
        if (start == null || end == null) {
            return "";
        }
        return formatDateTime(start) + " – " + formatWindowEnd(start, end);
    }

    /** The end of a pickup window: time only on the same Dhaka day, date and time when it ends on a later day. */
    public static String formatWindowEnd(Instant start, Instant end) {
        if (start == null || end == null) {
            return "";
        }
        boolean sameDay = start.atZone(DHAKA).toLocalDate().equals(end.atZone(DHAKA).toLocalDate());
        return sameDay ? formatTime(end) : formatDateTime(end);
    }

    /** Compact countdown text such as "2d 4h", "3h 05m" or "12m". */
    public static String formatDuration(Duration d) {
        if (d == null || d.isNegative() || d.isZero()) {
            return "0m";
        }
        long days = d.toDays();
        long hours = d.toHoursPart();
        long minutes = d.toMinutesPart();
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + String.format("%02dm", minutes);
        }
        return Math.max(minutes, 1) + "m";
    }
}
