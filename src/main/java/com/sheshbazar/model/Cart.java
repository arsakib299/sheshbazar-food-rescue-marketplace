package com.sheshbazar.model;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Session cart. Collections: a Map from listing id to quantity, insertion-ordered.
 * It stores only ids and quantities; prices are always recomputed on the server.
 */
public class Cart implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_PER_ITEM = 10;

    private final Map<Long, Integer> items = new LinkedHashMap<>();

    public void add(long listingId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        items.merge(listingId, quantity, (a, b) -> Math.min(MAX_PER_ITEM, a + b));
    }

    public void update(long listingId, int quantity) {
        if (quantity <= 0) {
            items.remove(listingId);
        } else {
            items.put(listingId, Math.min(MAX_PER_ITEM, quantity));
        }
    }

    public void remove(long listingId) {
        items.remove(listingId);
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int getCount() {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Map<Long, Integer> getItems() {
        return Collections.unmodifiableMap(items);
    }
}
