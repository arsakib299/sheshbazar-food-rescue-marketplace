package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingFactory;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.ListingType;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.RescueBoxListing;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ListingQuery;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.strategy.DiscountEngine;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcListingRepository extends JdbcSupport implements ListingRepository {
    private static final String SELECT = """
            SELECT l.*,
                   b.batch_number, b.quantity AS b_quantity, b.initial_quantity AS b_initial, b.expiry_at AS b_expiry,
                   b.status AS b_status, b.created_at AS b_created,
                   sh.name AS shop_name, sh.address AS shop_address, sh.area AS shop_area, sh.category AS shop_category,
                   sh.lat AS shop_lat, sh.lon AS shop_lon, sh.zone_id AS shop_zone, sh.seller_id AS shop_seller,
                   z.name AS zone_name, se.status AS seller_status, su.active AS seller_active, su.email LIKE '%.test' AS demo_shop,
                   pi.updated_at AS image_at, pi.credit AS image_credit, pi.license AS image_license,
                   pi.license_url AS image_license_url, pi.source_url AS image_source
            FROM listings l
            JOIN shops sh ON sh.id = l.shop_id
            JOIN zones z ON z.id = sh.zone_id
            JOIN sellers se ON se.user_id = sh.seller_id
            JOIN users su ON su.id = sh.seller_id
            LEFT JOIN batches b ON b.id = l.batch_id
            LEFT JOIN product_images pi ON pi.product_id = l.product_id
            """;

    /** SQL half of the availability rule; the Java half is Listing.isAvailableAt(). */
    private static final String AVAILABLE = """
             WHERE l.status = 'ACTIVE' AND se.status = 'VERIFIED' AND su.active = TRUE
               AND l.sell_until > ? AND l.pickup_end > ?
               AND ((l.type = 'SINGLE' AND b.status = 'ACTIVE' AND b.quantity > 0 AND b.expiry_at > ?)
                    OR (l.type = 'RESCUE_BOX' AND l.box_remaining > 0))
            """;

    /** Matches a tag list in which the seller stated the allergens. */
    static final String STATED_ALLERGENS = "(^|,)(" + java.util.stream.Stream.concat(
            java.util.stream.Stream.of(com.sheshbazar.model.DietaryTag.NO_ALLERGENS),
            com.sheshbazar.model.DietaryTags.ALLERGENS.stream()).map(Enum::name)
            .collect(java.util.stream.Collectors.joining("|")) + ")(,|$)";

    public JdbcListingRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Listing> findById(long id) {
        return queryOne(SELECT + " WHERE l.id = ?", JdbcListingRepository::map, id);
    }

    @Override
    public long insert(Listing l) {
        Long productId = null;
        Long batchId = null;
        Integer boxTotal = null;
        DiscountType discountType = DiscountType.NONE;
        BigDecimal discountValue = BigDecimal.ZERO;
        // Polymorphism: subtype-specific columns.
        if (l instanceof SingleItemListing s) {
            productId = s.getProductId();
            batchId = s.getBatch().getId();
            discountType = s.getDiscount().getType();
            discountValue = s.getDiscount().getValue();
        } else if (l instanceof RescueBoxListing r) {
            boxTotal = r.getBoxTotal();
        }
        long id = insert("""
                        INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type,
                            original_price, floor_price, box_total, box_remaining, discount_type, discount_value,
                            pickup_start, pickup_end, listed_at, sell_until, status, created_at, dietary_tags)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                l.getType(), l.getShopId(), productId, batchId, l.getTitle(), l.getDescription(), l.getCategory(),
                l.getFoodType(), l.getOriginalPrice(), l.getFloorPrice(), boxTotal, boxTotal, discountType,
                discountValue, l.getPickupWindow().getStart(), l.getPickupWindow().getEnd(),
                l.getExpiryWindow().getListedAt(), l.getExpiryWindow().getSellUntil(), l.getStatus(), l.getCreatedAt(),
                l.getDietaryTags().toDb());
        l.setId(id);
        return id;
    }

    @Override
    public List<Listing> findByShop(long shopId) {
        return query(SELECT + """
                 WHERE l.shop_id = ? AND l.status <> 'REMOVED'
                 ORDER BY FIELD(l.status, 'ACTIVE', 'PAUSED', 'EXPIRED'), l.sell_until""",
                JdbcListingRepository::map, shopId);
    }

    @Override
    public List<Listing> search(ListingQuery q) {
        StringBuilder sql = new StringBuilder(SELECT).append(AVAILABLE);
        List<Object> params = new ArrayList<>(List.of(q.now(), q.now(), q.expiryCutoff()));
        if (q.text() != null && !q.text().isBlank()) {
            sql.append(" AND (l.title LIKE ? OR l.description LIKE ? OR sh.name LIKE ?)");
            String like = likePattern(q.text().trim());
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (q.category() != null) {
            sql.append(" AND l.category = ?");
            params.add(q.category());
        }
        if (q.type() != null) {
            sql.append(" AND l.type = ?");
            params.add(q.type());
        }
        if (q.diet() != null) {
            sql.append(" AND FIND_IN_SET(?, l.dietary_tags) > 0");
            params.add(q.diet().name());
        }
        if (q.freeFrom() != null) {
            // Only deals whose seller stated the allergens (some ticked, or "no allergens"), without this one.
            sql.append(" AND l.dietary_tags REGEXP ? AND FIND_IN_SET(?, l.dietary_tags) = 0");
            params.add(STATED_ALLERGENS);
            params.add(q.freeFrom().name());
        }
        if (q.shopId() != null) {
            sql.append(" AND l.shop_id = ?");
            params.add(q.shopId());
        }
        if (q.box() != null) {
            // Bounding-box pre-filter (uses idx_shops_coords); exact Haversine filtering happens in Java.
            sql.append(" AND sh.lat BETWEEN ? AND ? AND sh.lon BETWEEN ? AND ?");
            params.add(q.box().minLat());
            params.add(q.box().maxLat());
            params.add(q.box().minLon());
            params.add(q.box().maxLon());
        }
        sql.append(" ORDER BY l.sell_until LIMIT ?");
        params.add(q.limit());
        return query(sql.toString(), JdbcListingRepository::map, params.toArray());
    }

    @Override
    public List<Listing> findModerationQueue() {
        return query(SELECT + """
                 WHERE l.status = 'PAUSED' OR (l.report_count > 0 AND l.status = 'ACTIVE')
                 ORDER BY l.report_count DESC, l.created_at DESC""", JdbcListingRepository::map);
    }

    @Override
    public List<Listing> findAllForAdmin(ListingStatus statusOrNull) {
        if (statusOrNull == null) {
            return query(SELECT + " ORDER BY l.created_at DESC LIMIT 200", JdbcListingRepository::map);
        }
        return query(SELECT + " WHERE l.status = ? ORDER BY l.created_at DESC LIMIT 200",
                JdbcListingRepository::map, statusOrNull);
    }

    @Override
    public List<SingleItemListing> findOpenSingleItems() {
        return query(SELECT + " WHERE l.type = 'SINGLE' AND l.status IN ('ACTIVE', 'PAUSED')",
                rs -> (SingleItemListing) map(rs));
    }

    @Override
    public void updateStatus(long listingId, ListingStatus status) {
        update("UPDATE listings SET status = ? WHERE id = ?", status, listingId);
    }

    @Override
    public void updateDiscount(long listingId, DiscountType type, BigDecimal value) {
        update("UPDATE listings SET discount_type = ?, discount_value = ? WHERE id = ?", type, value, listingId);
    }

    @Override
    public void updateWindows(long listingId, Instant pickupStart, Instant pickupEnd, Instant sellUntil) {
        update("UPDATE listings SET pickup_start = ?, pickup_end = ?, sell_until = ? WHERE id = ?",
                pickupStart, pickupEnd, sellUntil, listingId);
    }

    @Override
    public void updateSellUntil(long listingId, Instant sellUntil) {
        update("UPDATE listings SET sell_until = ? WHERE id = ?", sellUntil, listingId);
    }

    @Override
    public int updateDietaryTagsForProduct(long productId, String dietaryTags) {
        return update("UPDATE listings SET dietary_tags = ? WHERE product_id = ? AND status IN ('ACTIVE', 'PAUSED')",
                dietaryTags, productId);
    }

    @Override
    public int updateDetailsForProduct(long productId, String title, String description,
                                       com.sheshbazar.model.ProductCategory category) {
        return update("""
                        UPDATE listings SET title = ?, description = ?, category = ?
                        WHERE product_id = ? AND type = 'SINGLE' AND status IN ('ACTIVE', 'PAUSED')""",
                title, description, category, productId);
    }

    @Override
    public int incrementReportCount(long listingId) {
        update("UPDATE listings SET report_count = report_count + 1 WHERE id = ?", listingId);
        return (int) queryLong("SELECT report_count FROM listings WHERE id = ?", listingId);
    }

    @Override
    public void resetReportCount(long listingId) {
        update("UPDATE listings SET report_count = 0 WHERE id = ?", listingId);
    }

    @Override
    public boolean decrementBoxes(long listingId, int quantity) {
        return update("""
                UPDATE listings SET box_remaining = box_remaining - ?
                WHERE id = ? AND type = 'RESCUE_BOX' AND box_remaining >= ? AND status = 'ACTIVE'""",
                quantity, listingId, quantity) == 1;
    }

    @Override
    public void restoreBoxes(long listingId, int quantity) {
        update("UPDATE listings SET box_remaining = LEAST(box_total, box_remaining + ?) WHERE id = ?",
                quantity, listingId);
    }

    @Override
    public int expireByBatch(long batchId) {
        return update("UPDATE listings SET status = 'EXPIRED' WHERE batch_id = ? AND status IN ('ACTIVE', 'PAUSED')",
                batchId);
    }

    @Override
    public int expireEnded(Instant now) {
        return update("""
                UPDATE listings SET status = 'EXPIRED'
                WHERE status IN ('ACTIVE', 'PAUSED') AND (sell_until <= ? OR pickup_end <= ?)""", now, now);
    }

    @Override
    public long countActive(Instant now) {
        return queryLong("""
                SELECT COUNT(*) FROM listings l LEFT JOIN batches b ON b.id = l.batch_id
                WHERE l.status = 'ACTIVE' AND l.sell_until > ? AND l.pickup_end > ?
                  AND ((l.type = 'SINGLE' AND b.quantity > 0) OR (l.type = 'RESCUE_BOX' AND l.box_remaining > 0))""",
                now, now);
    }

    /** Factory pattern: the type column picks the Listing subclass. */
    private static Listing map(ResultSet rs) throws SQLException {
        ListingType type = enumOf(ListingType.class, rs, "type");
        Listing l = ListingFactory.blank(type);
        l.setId(rs.getLong("id"));
        l.setShopId(rs.getLong("shop_id"));
        l.setTitle(rs.getString("title"));
        l.setDescription(rs.getString("description"));
        l.setDietaryTags(com.sheshbazar.model.DietaryTags.fromDb(rs.getString("dietary_tags")));
        l.setCategory(enumOf(ProductCategory.class, rs, "category"));
        l.setFoodType(enumOf(FoodType.class, rs, "food_type"));
        l.setOriginalPrice(money(rs, "original_price"));
        l.setFloorPrice(money(rs, "floor_price"));
        l.setPickupWindow(new PickupWindow(instant(rs, "pickup_start"), instant(rs, "pickup_end")));
        l.setExpiryWindow(new ExpiryWindow(instant(rs, "listed_at"), instant(rs, "sell_until")));
        l.setStatus(enumOf(ListingStatus.class, rs, "status"));
        l.setReportCount(rs.getInt("report_count"));
        l.setCreatedAt(instant(rs, "created_at"));

        if (l instanceof SingleItemListing s) {
            s.setProductId(rs.getLong("product_id"));
            s.applyDiscount(DiscountEngine.strategyFor(enumOf(DiscountType.class, rs, "discount_type"),
                    rs.getBigDecimal("discount_value")));
            Batch b = new Batch();
            b.setId(rs.getLong("batch_id"));
            b.setProductId(s.getProductId());
            b.setBatchNumber(rs.getString("batch_number"));
            b.setQuantity(rs.getInt("b_quantity"));
            b.setInitialQuantity(rs.getInt("b_initial"));
            b.setExpiryAt(instant(rs, "b_expiry"));
            b.setStatus(enumOf(BatchStatus.class, rs, "b_status"));
            b.setCreatedAt(instant(rs, "b_created"));
            b.setProductName(s.getTitle());
            b.setFoodType(s.getFoodType());
            b.setListingId(s.getId());
            s.setBatch(b);
        } else if (l instanceof RescueBoxListing r) {
            r.setBoxTotal(rs.getInt("box_total"));
            r.setBoxRemaining(rs.getInt("box_remaining"));
        }

        Shop shop = new Shop();
        shop.setId(l.getShopId());
        shop.setSellerId(rs.getLong("shop_seller"));
        shop.setName(rs.getString("shop_name"));
        shop.setAddress(rs.getString("shop_address"));
        shop.setArea(rs.getString("shop_area"));
        shop.setCategory(enumOf(ShopCategory.class, rs, "shop_category"));
        shop.setZoneId(rs.getLong("shop_zone"));
        shop.setZoneName(rs.getString("zone_name"));
        shop.setLocation(new GeoPoint(rs.getDouble("shop_lat"), rs.getDouble("shop_lon")));
        // A disabled seller account counts as not verified: its deals cannot be bought, even from an old link or cart.
        shop.setVerified("VERIFIED".equals(rs.getString("seller_status")) && rs.getBoolean("seller_active"));
        shop.setDemo(rs.getBoolean("demo_shop"));
        l.setShop(shop);
        Instant imageAt = instant(rs, "image_at");
        if (imageAt != null) {
            l.setImage(rs.getLong("product_id"), imageAt.toEpochMilli(), rs.getString("image_credit"),
                    rs.getString("image_license"), rs.getString("image_license_url"), rs.getString("image_source"));
        }
        return l;
    }
}
