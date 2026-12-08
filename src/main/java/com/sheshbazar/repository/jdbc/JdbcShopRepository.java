package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ShopRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcShopRepository extends JdbcSupport implements ShopRepository {
    private static final String SELECT = """
            SELECT sh.*, z.name AS zone_name, se.status AS seller_status,
                   (SELECT u0.email LIKE '%.test' FROM users u0 WHERE u0.id = sh.seller_id) AS demo_shop,
                   (SELECT u1.active FROM users u1 WHERE u1.id = sh.seller_id) AS seller_active,
                   (SELECT i.updated_at FROM shop_images i WHERE i.shop_id = sh.id AND i.kind = 'LOGO') AS logo_at,
                   (SELECT i.updated_at FROM shop_images i WHERE i.shop_id = sh.id AND i.kind = 'COVER') AS cover_at
            FROM shops sh
            JOIN zones z ON z.id = sh.zone_id
            JOIN sellers se ON se.user_id = sh.seller_id
            """;

    public JdbcShopRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Shop> findById(long id) {
        return queryOne(SELECT + " WHERE sh.id = ?", JdbcShopRepository::map, id);
    }

    @Override
    public Optional<Shop> findBySellerId(long sellerId) {
        return queryOne(SELECT + " WHERE sh.seller_id = ?", JdbcShopRepository::map, sellerId);
    }

    @Override
    public long insert(Shop shop) {
        long id = insert("""
                        INSERT INTO shops (seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                shop.getSellerId(), shop.getName(), shop.getCategory(), shop.getAddress(), shop.getDivision(),
                shop.getDistrict(), shop.getArea(), shop.getZoneId(), shop.getLocation().getLat(),
                shop.getLocation().getLon(), shop.getCreatedAt());
        shop.setId(id);
        return id;
    }

    @Override
    public void update(Shop shop) {
        update("""
                        UPDATE shops SET name = ?, category = ?, address = ?, division = ?, district = ?, area = ?,
                               zone_id = ?, lat = ?, lon = ?, opens_at = ?, closes_at = ? WHERE id = ?""",
                shop.getName(), shop.getCategory(), shop.getAddress(), shop.getDivision(), shop.getDistrict(),
                shop.getArea(), shop.getZoneId(), shop.getLocation().getLat(), shop.getLocation().getLon(),
                shop.getOpensAt() == null ? null : Time.valueOf(shop.getOpensAt()),
                shop.getClosesAt() == null ? null : Time.valueOf(shop.getClosesAt()), shop.getId());
    }

    @Override
    public List<Shop> findPopular(int limit) {
        return query(SELECT + """
                 JOIN users u ON u.id = sh.seller_id
                 WHERE se.status = 'VERIFIED' AND u.active = TRUE
                 ORDER BY (SELECT COUNT(*) FROM orders o WHERE o.shop_id = sh.id AND o.status = 'COMPLETED') DESC,
                          (SELECT COUNT(*) FROM listings l WHERE l.shop_id = sh.id AND l.status = 'ACTIVE') DESC,
                          sh.name
                 LIMIT ?""", JdbcShopRepository::map, limit);
    }

    static Shop map(ResultSet rs) throws SQLException {
        Shop shop = new Shop();
        shop.setId(rs.getLong("id"));
        shop.setSellerId(rs.getLong("seller_id"));
        shop.setName(rs.getString("name"));
        shop.setCategory(enumOf(ShopCategory.class, rs, "category"));
        shop.setAddress(rs.getString("address"));
        shop.setDivision(rs.getString("division"));
        shop.setDistrict(rs.getString("district"));
        shop.setArea(rs.getString("area"));
        shop.setZoneId(rs.getLong("zone_id"));
        shop.setZoneName(rs.getString("zone_name"));
        shop.setLocation(new GeoPoint(rs.getDouble("lat"), rs.getDouble("lon")));
        shop.setCreatedAt(instant(rs, "created_at"));
        // A disabled seller account counts as not verified (hidden from customers, cannot sell).
        shop.setVerified("VERIFIED".equals(rs.getString("seller_status")) && rs.getBoolean("seller_active"));
        shop.setDemo(rs.getBoolean("demo_shop"));
        Time opens = rs.getTime("opens_at");
        Time closes = rs.getTime("closes_at");
        shop.setOpensAt(opens == null ? null : opens.toLocalTime());
        shop.setClosesAt(closes == null ? null : closes.toLocalTime());
        Instant logoAt = instant(rs, "logo_at");
        Instant coverAt = instant(rs, "cover_at");
        shop.setLogoVersion(logoAt == null ? 0 : logoAt.toEpochMilli());
        shop.setCoverVersion(coverAt == null ? 0 : coverAt.toEpochMilli());
        return shop;
    }
}
