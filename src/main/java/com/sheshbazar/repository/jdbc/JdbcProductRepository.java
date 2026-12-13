package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ProductRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcProductRepository extends JdbcSupport implements ProductRepository {
    private static final String SELECT = """
            SELECT p.*, (SELECT pi.updated_at FROM product_images pi WHERE pi.product_id = p.id) AS image_at
            FROM products p
            """;

    public JdbcProductRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Product> findById(long id) {
        return queryOne(SELECT + " WHERE p.id = ?", JdbcProductRepository::map, id);
    }

    @Override
    public long insert(Product p) {
        long id = insert("""
                        INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price,
                                              floor_price, active, created_at, dietary_tags, barcode)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                p.getShopId(), p.getName(), p.getDescription(), p.getCategory(), p.getFoodType(), p.getUnit(),
                p.getOriginalPrice(), p.getFloorPrice(), p.isActive(), p.getCreatedAt(), p.getDietaryTags().toDb(),
                p.getBarcode());
        p.setId(id);
        return id;
    }

    @Override
    public List<Product> findByShop(long shopId) {
        return query(SELECT + " WHERE p.shop_id = ? ORDER BY p.active DESC, p.name",
                JdbcProductRepository::map, shopId);
    }

    @Override
    public Optional<Product> findByBarcode(long shopId, String barcode) {
        return queryOne(SELECT + " WHERE p.shop_id = ? AND p.barcode = ?", JdbcProductRepository::map, shopId, barcode);
    }

    @Override
    public Optional<Product> findAnyByBarcode(String barcode) {
        return queryOne(SELECT + " WHERE p.barcode = ? ORDER BY p.created_at DESC LIMIT 1", JdbcProductRepository::map, barcode);
    }

    @Override
    public void updateBarcode(long productId, String barcode) {
        update("UPDATE products SET barcode = ? WHERE id = ?", barcode, productId);
    }

    @Override
    public void setActive(long productId, boolean active) {
        update("UPDATE products SET active = ? WHERE id = ?", active, productId);
    }

    @Override
    public void updateDietaryTags(long productId, String dietaryTags) {
        update("UPDATE products SET dietary_tags = ? WHERE id = ?", dietaryTags, productId);
    }

    @Override
    public void updateDetails(Product p) {
        update("""
                        UPDATE products SET name = ?, description = ?, category = ?, food_type = ?, unit = ?,
                                            original_price = ?, floor_price = ?
                        WHERE id = ?""",
                p.getName(), p.getDescription(), p.getCategory(), p.getFoodType(), p.getUnit(), p.getOriginalPrice(),
                p.getFloorPrice(), p.getId());
    }

    private static Product map(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setShopId(rs.getLong("shop_id"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setDietaryTags(com.sheshbazar.model.DietaryTags.fromDb(rs.getString("dietary_tags")));
        p.setCategory(enumOf(ProductCategory.class, rs, "category"));
        p.setFoodType(enumOf(FoodType.class, rs, "food_type"));
        p.setBarcode(rs.getString("barcode"));
        p.setUnit(rs.getString("unit"));
        p.setPricing(money(rs, "original_price"), money(rs, "floor_price"));
        p.setActive(rs.getBoolean("active"));
        p.setCreatedAt(instant(rs, "created_at"));
        Instant imageAt = instant(rs, "image_at");
        p.setImageVersion(imageAt == null ? 0 : imageAt.toEpochMilli());
        return p;
    }
}
