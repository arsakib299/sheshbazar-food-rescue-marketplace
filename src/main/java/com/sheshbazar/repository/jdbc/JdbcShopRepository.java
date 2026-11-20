package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ShopRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcShopRepository extends JdbcSupport implements ShopRepository {
    private static final String SELECT = """
            SELECT sh.*, z.name AS zone_name, se.status AS seller_status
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
                               zone_id = ?, lat = ?, lon = ? WHERE id = ?""",
                shop.getName(), shop.getCategory(), shop.getAddress(), shop.getDivision(), shop.getDistrict(),
                shop.getArea(), shop.getZoneId(), shop.getLocation().getLat(), shop.getLocation().getLon(), shop.getId());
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
        shop.setVerified("VERIFIED".equals(rs.getString("seller_status")));
        return shop;
    }
}
