package com.sheshbazar.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Platform growth for the admin: daily counts (Bangladesh dates) and shops that stopped posting deals. Demo accounts are left out. */
public interface GrowthRepository {

    Map<LocalDate, Long> newCustomersByDay(Instant since);

    Map<LocalDate, Long> newShopsByDay(Instant since);

    /** Orders confirmed (placed and paid or booked), by the day they were confirmed. */
    Map<LocalDate, Long> ordersByDay(Instant since);

    /** Food items handed over in collected orders, by the day they were collected. */
    Map<LocalDate, Long> itemsRescuedByDay(Instant since);

    record QuietShop(long shopId, long sellerId, String shopName, String ownerName, String mobile, Instant joinedAt, Instant lastDealAt) {
        public long getShopId() {
            return shopId;
        }

        public long getSellerId() {
            return sellerId;
        }

        public String getShopName() {
            return shopName;
        }

        public String getOwnerName() {
            return ownerName;
        }

        public String getMobile() {
            return mobile;
        }

        public Instant getJoinedAt() {
            return joinedAt;
        }

        public Instant getLastDealAt() {
            return lastDealAt;
        }
    }

    /** Verified, active real shops whose last deal was published before {@code before} (or never). */
    List<QuietShop> quietShops(Instant before);
}
