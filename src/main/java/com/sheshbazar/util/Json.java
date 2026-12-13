package com.sheshbazar.util;

/** Minimal JSON writing helpers for the small map API (no JSON library in the stack). */
public final class Json {

    private Json() {
    }

    /** A JSON string literal with all required escapes, or null. */
    public static String str(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2).append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                // Escaping < > & keeps the payload safe even if it were ever embedded in HTML.
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> {
                    if (c < 0x20 || c == ' ' || c == ' ') {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** A number rounded to six decimals (about 10 cm for coordinates). */
    public static String num(double value) {
        return String.format(java.util.Locale.ROOT, "%.6f", value);
    }

    /** The text of one string field anywhere in a JSON document, or null. Enough for reading a few known fields. */
    public static String field(String json, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + java.util.regex.Pattern.quote(name) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        if (!m.find()) {
            return null;
        }
        String raw = m.group(1);
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char e = raw.charAt(++i);
            switch (e) {
                case 'n', 'r', 't', 'b', 'f' -> out.append(' ');
                case 'u' -> {
                    if (i + 4 < raw.length()) {
                        try {
                            out.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                        } catch (NumberFormatException ignored) {
                            out.append(' ');
                        }
                    }
                    i += 4;
                }
                default -> out.append(e);
            }
        }
        return out.toString();
    }
}
