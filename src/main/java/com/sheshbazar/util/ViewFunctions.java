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

    /**
     * A message argument for {@code <fmt:param>}. {@code <fmt:message>} does not escape its output, and arguments
     * often carry text other people typed (shop names, product titles, customer names), so text is HTML-escaped.
     * Numbers are passed through unchanged so they keep the page language's digits.
     */
    public static Object arg(Object value) {
        return value instanceof CharSequence text ? escapeHtml(text.toString()) : value;
    }

    /** Same escaping as JSTL's fn:escapeXml (safe in element content and in quoted attributes). */
    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&#034;");
                case '\'' -> out.append("&#039;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /** Pickup window with both dates when it crosses midnight (Dhaka time). */
    public static String pickupWindow(com.sheshbazar.model.PickupWindow window) {
        return window == null ? "" : TimeUtil.formatWindow(window.getStart(), window.getEnd());
    }

    /** End part of a pickup window (for two-line layouts such as the seller order table). */
    public static String pickupEnd(com.sheshbazar.model.PickupWindow window) {
        return window == null ? "" : TimeUtil.formatWindowEnd(window.getStart(), window.getEnd());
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

    private static final String[] BN_MONTHS = {"জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট",
            "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"};

    /** Percent-encodes a value for a URL query (share links). */
    public static String urlEncode(String value) {
        return value == null ? "" : java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** "December 2026", or "ডিসেম্বর ২০২৬" on Bangla pages. */
    public static String month(java.time.YearMonth month, String lang) {
        if (month == null) {
            return "";
        }
        if ("bn".equals(lang)) {
            return BN_MONTHS[month.getMonthValue() - 1] + " " + bangla(month.getYear());
        }
        return month.getMonth().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear();
    }

    private static String bangla(long number) {
        StringBuilder out = new StringBuilder();
        for (char c : String.valueOf(number).toCharArray()) {
            out.append((char) ('০' + (c - '0')));
        }
        return out.toString();
    }

    private static String count(long n, String english, String bangla, String lang) {
        return "bn".equals(lang) ? bangla(n) + " " + bangla : n + " " + english + (n == 1 ? "" : "s");
    }

    /** True with more than 10 days left: then a customer is shown the date as well as the time left. */
    public static boolean far(Instant now, Instant end) {
        return now != null && end != null && Duration.between(now, end).compareTo(Duration.ofDays(10)) > 0;
    }

    /** How long an item stays good, as customers read it: "17 days 4 hours left" or "5 hours 49 minutes left"; app.js keeps it running. */
    public static String left(Instant now, Instant end, String lang) {
        if (now == null || end == null || !end.isAfter(now)) {
            return "";
        }
        Duration left = Duration.between(now, end);
        long days = left.toDays();
        String big = days > 0 ? count(days, "day", "দিন", lang) : left.toHours() > 0 ? count(left.toHours(), "hour", "ঘণ্টা", lang) : "";
        long rest = days > 0 ? left.toHoursPart() : left.toMinutesPart();
        String small = rest == 0 && !big.isEmpty() ? "" : days > 0 ? count(rest, "hour", "ঘণ্টা", lang) : count(rest, "minute", "মিনিট", lang);
        String text = (big + " " + small).trim();
        return "bn".equals(lang) ? "আর " + text : text + " left";
    }

    /** The same text with Bangla digits on Bangla pages. */
    public static String digits(String text, String lang) {
        if (text == null || !"bn".equals(lang)) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        text.chars().forEach(c -> out.append((char) (c >= '0' && c <= '9' ? c - '0' + '০' : c)));
        return out.toString();
    }

    /** "30 December 2026", shown next to the time left when that is more than 10 days. */
    public static String day(Instant end, String lang) {
        java.time.LocalDate day = end.atZone(TimeUtil.DHAKA).toLocalDate();
        return ("bn".equals(lang) ? bangla(day.getDayOfMonth()) : String.valueOf(day.getDayOfMonth())) + " "
                + month(java.time.YearMonth.from(day), lang);
    }
}
