package com.sheshbazar.service;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Subject, plain text and HTML of an e-mail that carries a one-time code, in the reader's language. The texts come
 * from the message bundles under a prefix: {@code <prefix>.subject} ({0} = code), {@code .intro}, {@code .validity}
 * ({0} = minutes), {@code .ignore} and {@code .text} ({0} = code, {1} = minutes).
 */
final class CodeEmail {

    private CodeEmail() {
    }

    static String[] build(String prefix, String code, long minutes, Locale locale) {
        ResourceBundle b = ResourceBundle.getBundle("messages", locale == null ? Locale.ENGLISH : locale);
        String subject = MessageFormat.format(b.getString(prefix + ".subject"), code);
        String text = MessageFormat.format(b.getString(prefix + ".text"), code, minutes);
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:480px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#1b6f41;margin:0 0 12px\">SheshBazar</h2>"
                + "<p>" + escape(b.getString(prefix + ".intro")) + "</p>"
                + "<p style=\"font-size:32px;font-weight:bold;letter-spacing:6px;margin:16px 0\">" + code + "</p>"
                + "<p>" + escape(MessageFormat.format(b.getString(prefix + ".validity"), minutes)) + "</p>"
                + "<p style=\"color:#6b7280;font-size:13px\">" + escape(b.getString(prefix + ".ignore")) + "</p></div>";
        return new String[] {subject, text, html};
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
