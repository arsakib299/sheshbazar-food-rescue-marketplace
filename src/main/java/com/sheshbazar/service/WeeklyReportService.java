package com.sheshbazar.service;

import com.sheshbazar.model.Money;
import com.sheshbazar.repository.WeeklyReportRepository;
import com.sheshbazar.repository.WeeklyReportRepository.Recipient;
import com.sheshbazar.repository.WeeklyReportRepository.Week;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.util.TimeUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.function.LongFunction;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Weekly report e-mail for sellers: every Monday from 9:00 (Bangladesh time) each approved shop gets last week's
 * numbers (Monday to Sunday): orders collected, food rescued, sales, commission, what the shop keeps, what customers
 * saved, no-shows and how many deals are live right now, with a nudge when there are none. Each week is sent to a
 * shop at most once (recorded before sending). Demo addresses (.test and similar) never get mail.
 */
public class WeeklyReportService {
    private static final Logger LOG = Logger.getLogger(WeeklyReportService.class.getName());
    static final LocalTime SEND_FROM = LocalTime.of(9, 0);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final WeeklyReportRepository reports;
    private final EmailSender email;
    private final String siteUrl;
    private final LongFunction<String> unsubscribeUrl;
    private final Clock clock;
    private Instant lastRun;
    private LocalDate doneWeek;

    /** @param unsubscribeUrl builds the signed "stop this e-mail" link for a shop id */
    public WeeklyReportService(WeeklyReportRepository reports, EmailSender email, String siteUrl,
                               LongFunction<String> unsubscribeUrl, Clock clock) {
        this.reports = reports;
        this.email = email;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        this.unsubscribeUrl = unsubscribeUrl;
        this.clock = clock;
    }

    /** Background job (runs often; does real work at most every 5 minutes and once per week). */
    public void runIfDue() {
        Instant now = clock.instant();
        if (lastRun != null && now.isBefore(lastRun.plusSeconds(300))) {
            return;
        }
        lastRun = now;
        LocalDate week = reportedWeek(now);
        if (week == null || week.equals(doneWeek) || !email.isEnabled()) {
            return;
        }
        int sent = 0;
        for (Recipient r : reports.recipients()) {
            if (!deliverable(r.email()) || !reports.claim(r.shopId(), week, now)) {
                continue;
            }
            try {
                String[] m = mail(r, week, now);
                if (email.send(r.email(), m[0], m[1], m[2])) {
                    sent++;
                } else {
                    LOG.warning("Weekly report for shop " + r.shopId() + " was not sent");
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Weekly report for shop " + r.shopId() + " failed", e);
            }
        }
        doneWeek = week;
        if (sent > 0) {
            LOG.info("Weekly reports for the week of " + week + " sent to " + sent + " shop(s)");
        }
    }

    /** The Monday of the week to report on, once this week's Monday 9:00 (Bangladesh time) has passed; else null. */
    static LocalDate reportedWeek(Instant now) {
        var local = now.atZone(TimeUtil.DHAKA);
        LocalDate monday = local.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (local.toLocalDate().equals(monday) && local.toLocalTime().isBefore(SEND_FROM)) {
            return null;
        }
        return monday.minusWeeks(1);
    }

    static Instant start(LocalDate day) {
        return day.atStartOfDay(TimeUtil.DHAKA).toInstant();
    }

    /** False for demo and reserved addresses (.test, .example, .invalid, .localhost, example.com/org/net). */
    static boolean deliverable(String address) {
        if (address == null || !address.contains("@")) {
            return false;
        }
        String domain = address.substring(address.lastIndexOf('@') + 1).trim().toLowerCase(Locale.ROOT);
        return !(domain.isEmpty() || domain.endsWith(".test") || domain.endsWith(".example") || domain.endsWith(".invalid")
                || domain.endsWith(".localhost") || domain.equals("localhost") || domain.matches("example\\.(com|org|net)"));
    }

    public boolean isEnabled(long shopId) {
        return reports.isEnabled(shopId);
    }

    public void setEnabled(long shopId, boolean on) {
        reports.setEnabled(shopId, on);
    }

    private String[] mail(Recipient r, LocalDate week, Instant now) {
        Week w = reports.week(r.shopId(), start(week), start(week.plusWeeks(1)));
        Week before = reports.week(r.shopId(), start(week.minusWeeks(1)), start(week));
        long live = reports.liveDeals(r.shopId(), now);
        return mail(r.shopName(), week, w, before.gross(), live, siteUrl + "/seller/earnings",
                siteUrl + "/seller/products", unsubscribeUrl.apply(r.shopId()));
    }

    /** Subject, text and HTML of the report, in English and Bangla (no network; unit-tested). */
    static String[] mail(String shop, LocalDate week, Week w, Money grossBefore, long liveDeals, String earningsUrl,
                         String newDealUrl, String unsubscribeUrl) {
        String range = DAY.format(week) + " – " + DAY_YEAR.format(week.plusDays(6));
        long co2 = Math.round(w.items() * ImpactService.KG_CO2E_PER_ITEM);
        String trend = trend(w.gross(), grossBefore);
        String subject = shop + ": " + w.orders() + " order(s), " + w.gross().format() + " last week | গত সপ্তাহের রিপোর্ট";

        String[][] rows = {
                {"Orders collected", "সংগ্রহ হওয়া অর্ডার", String.valueOf(w.orders())},
                {"Food rescued", "বাঁচানো খাবার", w.items() + " item(s) · ~" + co2 + " kg CO₂e"},
                {"Sales", "বিক্রি", w.gross().format() + (trend.isEmpty() ? "" : " (" + trend + ")")},
                {"Commission", "কমিশন", w.commission().format()},
                {"You keep", "আপনার আয়", w.net().format()},
                {"Customers saved", "ক্রেতারা বাঁচিয়েছেন", w.savings().format()},
        };
        String nudgeEn;
        String nudgeBn;
        if (liveDeals == 0) {
            nudgeEn = "You have no live deals right now. List today's surplus so customers nearby can find it.";
            nudgeBn = "এখন আপনার কোনো চালু ডিল নেই। আজকের বাড়তি খাবার তুলে দিন, কাছের ক্রেতারা খুঁজে পাবেন।";
        } else {
            nudgeEn = "You have " + liveDeals + " live deal(s) right now.";
            nudgeBn = "এখন আপনার " + liveDeals + "টি ডিল চালু আছে।";
        }
        String noShowEn = w.noShows() == 0 ? "" : w.noShows() + " order(s) were not collected (no-show).";
        String noShowBn = w.noShows() == 0 ? "" : w.noShows() + "টি অর্ডার কেউ নিতে আসেনি (নো-শো)।";

        StringBuilder text = new StringBuilder();
        text.append("SheshBazar weekly report | সাপ্তাহিক রিপোর্ট\n").append(shop).append(", ").append(range).append("\n\n");
        for (String[] row : rows) {
            text.append(row[0]).append(" / ").append(row[1]).append(": ").append(row[2]).append('\n');
        }
        if (!noShowEn.isEmpty()) {
            text.append('\n').append(noShowEn).append('\n').append(noShowBn).append('\n');
        }
        text.append('\n').append(nudgeEn).append('\n').append(nudgeBn).append("\n\n")
                .append("Earnings / আয়ের হিসাব: ").append(earningsUrl).append('\n');
        if (liveDeals == 0) {
            text.append("New deal / নতুন ডিল: ").append(newDealUrl).append('\n');
        }
        text.append("\nStop this weekly e-mail / এই সাপ্তাহিক ইমেইল বন্ধ করুন: ").append(unsubscribeUrl).append('\n');

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#1f2937\">")
                .append("<h2 style=\"color:#1b6f41;margin:0 0 4px\">SheshBazar</h2>")
                .append("<p style=\"margin:0 0 2px;font-size:18px\"><strong>Weekly report · সাপ্তাহিক রিপোর্ট</strong></p>")
                .append("<p style=\"margin:0 0 16px;color:#6b7280\">").append(esc(shop)).append(" · ").append(esc(range)).append("</p>")
                .append("<table style=\"width:100%;border-collapse:collapse;margin:0 0 16px\">");
        for (String[] row : rows) {
            html.append("<tr><td style=\"padding:8px 0;border-bottom:1px solid #e5e7eb\">").append(esc(row[0]))
                    .append("<br><span style=\"color:#6b7280;font-size:13px\">").append(esc(row[1])).append("</span></td>")
                    .append("<td style=\"padding:8px 0;border-bottom:1px solid #e5e7eb;text-align:right;font-weight:bold;font-size:16px\">")
                    .append(esc(row[2])).append("</td></tr>");
        }
        html.append("</table>");
        if (!noShowEn.isEmpty()) {
            html.append("<p style=\"margin:0 0 12px;color:#b45309\">").append(esc(noShowEn)).append("<br>").append(esc(noShowBn)).append("</p>");
        }
        html.append("<p style=\"margin:0 0 20px\">").append(esc(nudgeEn)).append("<br>").append(esc(nudgeBn)).append("</p>")
                .append("<p style=\"margin:0 0 24px\">");
        if (liveDeals == 0) {
            html.append(button(newDealUrl, "List a deal / ডিল দিন", true)).append(' ');
        }
        html.append(button(earningsUrl, "See earnings / আয় দেখুন", liveDeals != 0)).append("</p>")
                .append("<p style=\"color:#6b7280;font-size:12px;margin:0\">You get this every Monday as a SheshBazar seller. ")
                .append("<a href=\"").append(esc(unsubscribeUrl)).append("\" style=\"color:#6b7280\">")
                .append("Stop this weekly e-mail / এই সাপ্তাহিক ইমেইল বন্ধ করুন</a></p></div>");
        return new String[] {subject, text.toString(), html.toString()};
    }

    /** "+25% vs the week before", "-10% ...", "same as ..." or "" when there is nothing to compare. */
    static String trend(Money now, Money before) {
        if (before.isZero()) {
            return "";
        }
        BigDecimal pct = now.getAmount().subtract(before.getAmount()).multiply(BigDecimal.valueOf(100))
                .divide(before.getAmount(), 0, RoundingMode.HALF_UP);
        if (pct.signum() == 0) {
            return "same as the week before";
        }
        return (pct.signum() > 0 ? "+" : "") + pct.toPlainString() + "% vs the week before";
    }

    private static String button(String url, String label, boolean primary) {
        return "<a href=\"" + esc(url) + "\" style=\"display:inline-block;margin:0 6px 6px 0;padding:10px 18px;border-radius:8px;"
                + "text-decoration:none;font-weight:bold;" + (primary ? "background:#1b6f41;color:#fff" : "border:1px solid #1b6f41;color:#1b6f41")
                + "\">" + esc(label) + "</a>";
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
