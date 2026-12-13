package com.sheshbazar.model;

/** A product barcode (EAN-8, UPC-A, EAN-13 or GTIN-14) with a correct check digit. */
public final class Barcode {

    private Barcode() {
    }

    /** Digits only, or null when this is not a real barcode (typing mistake, wrong length). */
    public static String parse(String value) {
        String d = value == null ? "" : value.replaceAll("[\\s-]", "");
        if (!d.matches("\\d{8}|\\d{12,14}")) {
            return null;
        }
        int sum = 0;
        for (int i = d.length() - 2, weight = 3; i >= 0; i--, weight = 4 - weight) {
            sum += (d.charAt(i) - '0') * weight;
        }
        return (10 - sum % 10) % 10 == d.charAt(d.length() - 1) - '0' ? d : null;
    }
}
