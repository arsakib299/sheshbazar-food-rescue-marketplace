package com.sheshbazar.service;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.sheshbazar.util.TimeUtil;

/**
 * The one look of every SheshBazar e-mail: a green header with the name, a white card and a quiet footer. Built from
 * tables and inline styles only, because mail programs ignore style sheets. All values are escaped here.
 */
final class MailLayout {
    private static final String GREEN = "#1b6f41";
    private static final String MUTED = "#5f6b64";

    private MailLayout() {
    }

    /** Everything before the content; {@code title} is the heading of the card. */
    static String open(String title) {
        return "<div style=\"background:#f4f2ec;padding:24px 12px;font-family:Arial,Helvetica,sans-serif\">"
                + "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"width:100%;max-width:600px;margin:0 auto;"
                + "background:#ffffff;border:1px solid #e3dfd3;border-radius:10px;border-collapse:separate;overflow:hidden\">"
                + "<tr><td style=\"background:" + GREEN + ";padding:16px 28px;color:#ffffff;font-size:20px;font-weight:bold\">SheshBazar</td></tr>"
                + "<tr><td style=\"padding:28px;color:#1f2937;font-size:15px;line-height:1.6\">"
                + "<h1 style=\"margin:0 0 16px;font-size:21px;line-height:1.35;color:#10291d\">" + esc(title) + "</h1>";
    }

    /** Everything after the content; {@code footerHtml} says why the reader gets this e-mail (already escaped). */
    static String close(String footerHtml) {
        return "</td></tr><tr><td style=\"padding:16px 28px;background:#faf8f3;border-top:1px solid #e3dfd3;color:" + MUTED
                + ";font-size:12px;line-height:1.6\">" + footerHtml + (footerHtml.isEmpty() ? "" : "<br>")
                + "SheshBazar · Dhaka, Bangladesh</td></tr></table></div>";
    }

    static String p(String text) {
        return "<p style=\"margin:0 0 14px\">" + esc(text) + "</p>";
    }

    static String small(String text) {
        return "<p style=\"margin:0 0 14px;color:" + MUTED + ";font-size:13px\">" + esc(text) + "</p>";
    }

    static String tableOpen() {
        return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"width:100%;border-collapse:collapse;margin:4px 0 20px;font-size:15px\">";
    }

    static String row(String label, String value) {
        return "<tr><td style=\"padding:9px 14px 9px 0;border-bottom:1px solid #ece8dc;color:" + MUTED + ";width:38%;vertical-align:top\">"
                + esc(label) + "</td><td style=\"padding:9px 0;border-bottom:1px solid #ece8dc;vertical-align:top\"><strong>"
                + esc(value) + "</strong></td></tr>";
    }

    static String code(String label, String code) {
        return "<div style=\"background:#eef6f1;border:1px solid #cfe3d6;border-radius:8px;padding:16px;text-align:center;margin:4px 0 20px\">"
                + "<div style=\"color:" + MUTED + ";font-size:13px\">" + esc(label) + "</div>"
                + "<div style=\"font-size:32px;font-weight:bold;letter-spacing:6px;color:#10291d\">" + esc(code) + "</div></div>";
    }

    static String button(String url, String label, boolean primary) {
        return "<a href=\"" + esc(url) + "\" style=\"display:inline-block;margin:0 8px 8px 0;padding:12px 22px;border-radius:8px;"
                + "font-weight:bold;text-decoration:none;border:1px solid " + GREEN + ";"
                + (primary ? "background:" + GREEN + ";color:#ffffff" : "background:#ffffff;color:" + GREEN) + "\">" + esc(label) + "</a>";
    }

    static String buttons(String... html) {
        return "<p style=\"margin:4px 0 16px\">" + String.join("", html) + "</p>";
    }

    /** A map picture of the shop that opens directions; {@code site} is the address of the website. */
    static String map(String site, long shopId, String alt) {
        return "<a href=\"" + esc(directions(site, shopId)) + "\"><img src=\"" + esc(site + "/map/shop?id=" + shopId) + "\" alt=\"" + esc(alt)
                + "\" width=\"544\" style=\"display:block;width:100%;max-width:544px;height:auto;border:1px solid #e3dfd3;border-radius:8px\"></a>"
                + "<p style=\"margin:4px 0 16px;color:" + MUTED + ";font-size:11px\">Map © OpenStreetMap contributors</p>";
    }

    static String directions(String site, long shopId) {
        return site + "/map/directions?id=" + shopId;
    }

    /** The website address in front of {@code path} in one of its links, or null. */
    static String siteOf(String url, String path) {
        int i = url == null ? -1 : url.indexOf(path);
        return i <= 0 ? null : url.substring(0, i);
    }

    /** "Sunday, 13 December, 7:19 PM" or "রবিবার, ১৩ ডিসেম্বর, ৭:১৯ PM" (Bangladesh time). */
    static String when(Instant at, Locale locale) {
        boolean bangla = "bn".equals(locale.getLanguage());
        String time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).format(at.atZone(TimeUtil.DHAKA));
        String day = DateTimeFormatter.ofPattern("EEEE, d MMMM", bangla ? locale : Locale.ENGLISH).format(at.atZone(TimeUtil.DHAKA));
        String s = day + ", " + time;
        if (bangla) {
            StringBuilder b = new StringBuilder();
            s.chars().forEach(c -> b.append((char) (c >= '0' && c <= '9' ? c - '0' + '০' : c)));
            s = b.toString();
        }
        return s;
    }

    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
