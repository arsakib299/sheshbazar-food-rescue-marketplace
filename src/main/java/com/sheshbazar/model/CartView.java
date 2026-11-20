package com.sheshbazar.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Server-priced view of the session cart, grouped by shop (one order per shop at checkout). */
public class CartView {
    private final Map<Long, List<Line>> byShop = new LinkedHashMap<>();
    private final List<Line> unavailable = new ArrayList<>();
    private Money total = Money.ZERO;
    private Money originalTotal = Money.ZERO;
    private int itemCount;

    public void add(Line line) {
        if (!line.available()) {
            unavailable.add(line);
            return;
        }
        byShop.computeIfAbsent(line.listing().getShopId(), k -> new ArrayList<>()).add(line);
        total = total.plus(line.getLineTotal());
        originalTotal = originalTotal.plus(line.listing().getOriginalPrice().times(line.quantity()));
        itemCount += line.quantity();
    }

    public List<List<Line>> getGroups() {
        return new ArrayList<>(byShop.values());
    }

    public List<Line> getUnavailable() {
        return unavailable;
    }

    public Money getTotal() {
        return total;
    }

    public Money getOriginalTotal() {
        return originalTotal;
    }

    public Money getSavings() {
        return originalTotal.minusOrZero(total);
    }

    public int getItemCount() {
        return itemCount;
    }

    public boolean isCheckoutReady() {
        return !byShop.isEmpty();
    }

    /** One cart line priced with the current payable price. */
    public record Line(Listing listing, int quantity, boolean available) {
        public Listing getListing() {
            return listing;
        }

        public int getQuantity() {
            return quantity;
        }

        public boolean isAvailable() {
            return available;
        }

        public Money getLineTotal() {
            return listing.getPayablePrice().times(quantity);
        }

        public Money getLineSavings() {
            return listing.getSavingsPerUnit().times(quantity);
        }

        public int getMaxQuantity() {
            return Math.min(Cart.MAX_PER_ITEM, Math.max(listing.getStock(), quantity));
        }
    }
}
