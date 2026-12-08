package com.sheshbazar.model;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A seller's edit that waits for an admin: a verified shop's name or category, or a product's details.
 * Only the fields that change are stored, with their old and new values.
 */
public class ChangeRequest {

    public enum Kind { SHOP, PRODUCT }

    public enum Status { PENDING, APPROVED, REJECTED, CANCELLED }

    /** One changed field as shown on the review page. */
    public record Field(String key, String oldValue, String newValue) {
    }

    private long id;
    private Kind kind;
    private long shopId;
    private Long productId;
    private long sellerId;
    private Map<String, String> oldValues = new LinkedHashMap<>();
    private Map<String, String> newValues = new LinkedHashMap<>();
    private String note;
    private Status status = Status.PENDING;
    private String adminNote;
    private Instant createdAt;
    private Instant decidedAt;
    private Long decidedBy;
    /** Display only: current shop name and product name. */
    private String shopName;
    private String productName;

    /** Stored form: one "field=value" line per field, the value URL-encoded so any text survives. */
    public static String encode(Map<String, String> values) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : values.entrySet()) {
            sb.append(e.getKey()).append('=')
                    .append(URLEncoder.encode(e.getValue() == null ? "" : e.getValue(), StandardCharsets.UTF_8))
                    .append('\n');
        }
        return sb.toString();
    }

    public static Map<String, String> decode(String stored) {
        Map<String, String> values = new LinkedHashMap<>();
        if (stored != null) {
            for (String line : stored.split("\n")) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    values.put(line.substring(0, eq), URLDecoder.decode(line.substring(eq + 1), StandardCharsets.UTF_8));
                }
            }
        }
        return values;
    }

    public List<Field> getFields() {
        List<Field> fields = new ArrayList<>();
        for (Map.Entry<String, String> e : newValues.entrySet()) {
            fields.add(new Field(e.getKey(), oldValues.getOrDefault(e.getKey(), ""), e.getValue()));
        }
        return fields;
    }

    public boolean isPending() {
        return status == Status.PENDING;
    }

    public boolean isProduct() {
        return kind == Kind.PRODUCT;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
    }

    public long getShopId() {
        return shopId;
    }

    public void setShopId(long shopId) {
        this.shopId = shopId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public long getSellerId() {
        return sellerId;
    }

    public void setSellerId(long sellerId) {
        this.sellerId = sellerId;
    }

    public Map<String, String> getOldValues() {
        return Collections.unmodifiableMap(oldValues);
    }

    public void setOldValues(Map<String, String> oldValues) {
        this.oldValues = new LinkedHashMap<>(oldValues);
    }

    public Map<String, String> getNewValues() {
        return Collections.unmodifiableMap(newValues);
    }

    public void setNewValues(Map<String, String> newValues) {
        this.newValues = new LinkedHashMap<>(newValues);
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = adminNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    public Long getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(Long decidedBy) {
        this.decidedBy = decidedBy;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }
}
