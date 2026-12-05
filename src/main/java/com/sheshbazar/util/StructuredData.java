package com.sheshbazar.util;

import com.sheshbazar.model.Listing;
import com.sheshbazar.model.Shop;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * schema.org data (JSON-LD) for search engines: a shop page is a Store, a deal page a Product with an Offer, so
 * Google can show the address, rating and price. Built from our own fields with strict JSON escaping; "<" is
 * written as < so a shop name can never close the script element.
 */
public final class StructuredData {

    private StructuredData() {
    }

    public static String store(Shop s, String pageUrl, String imageUrl) {
        StringBuilder j = new StringBuilder("{\"@context\":\"https://schema.org\",\"@type\":\"Store\"");
        field(j, "name", s.getName());
        field(j, "url", pageUrl);
        if (imageUrl != null) {
            field(j, "image", imageUrl);
        }
        j.append(",\"address\":{\"@type\":\"PostalAddress\"");
        field(j, "streetAddress", s.getAddress());
        field(j, "addressLocality", s.getArea());
        field(j, "addressRegion", s.getDistrict());
        j.append(",\"addressCountry\":\"BD\"}");
        if (s.getLocation() != null) {
            j.append(",\"geo\":{\"@type\":\"GeoCoordinates\",\"latitude\":").append(s.getLocation().getLat())
                    .append(",\"longitude\":").append(s.getLocation().getLon()).append('}');
        }
        if (s.getOpensAt() != null && s.getClosesAt() != null) {
            j.append(",\"openingHoursSpecification\":{\"@type\":\"OpeningHoursSpecification\",\"dayOfWeek\":[")
                    .append("\"Monday\",\"Tuesday\",\"Wednesday\",\"Thursday\",\"Friday\",\"Saturday\",\"Sunday\"]");
            field(j, "opens", s.getOpensAt().toString());
            field(j, "closes", s.getClosesAt().toString());
            j.append('}');
        }
        if (s.getRatingCount() > 0) {
            j.append(",\"aggregateRating\":{\"@type\":\"AggregateRating\"");
            field(j, "ratingValue", s.getRatingText());
            j.append(",\"reviewCount\":").append(s.getRatingCount()).append(",\"bestRating\":5,\"worstRating\":1}");
        }
        return j.append('}').toString();
    }

    public static String product(Listing l, String pageUrl, String imageUrl, boolean available) {
        StringBuilder j = new StringBuilder("{\"@context\":\"https://schema.org\",\"@type\":\"Product\"");
        field(j, "name", l.getTitle());
        if (l.getDescription() != null && !l.getDescription().isBlank()) {
            field(j, "description", l.getDescription());
        }
        if (imageUrl != null) {
            field(j, "image", imageUrl);
        }
        j.append(",\"offers\":{\"@type\":\"Offer\"");
        field(j, "url", pageUrl);
        field(j, "price", l.getPayablePrice().getAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        field(j, "priceCurrency", "BDT");
        field(j, "availability", available ? "https://schema.org/InStock" : "https://schema.org/SoldOut");
        if (l.getEndsAt() != null) {
            field(j, "priceValidUntil", DateTimeFormatter.ISO_LOCAL_DATE.format(l.getEndsAt().atZone(TimeUtil.DHAKA)));
        }
        if (l.getShop() != null) {
            j.append(",\"seller\":{\"@type\":\"Organization\"");
            field(j, "name", l.getShop().getName());
            j.append('}');
        }
        return j.append("}}").toString();
    }

    private static void field(StringBuilder j, String name, String value) {
        j.append(",\"").append(name).append("\":\"").append(escape(value == null ? "" : value)).append('"');
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                case '<' -> b.append("\\u003c");
                case '>' -> b.append("\\u003e");
                case '&' -> b.append("\\u0026");
                default -> {
                    if (c < 0x20 || c == 0x2028 || c == 0x2029) {
                        b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        return b.toString();
    }
}
