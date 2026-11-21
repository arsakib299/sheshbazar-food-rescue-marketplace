package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.ShopImage;
import com.sheshbazar.model.ShopImageKind;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ShopImageRepository;

import java.util.Optional;

public class JdbcShopImageRepository extends JdbcSupport implements ShopImageRepository {

    public JdbcShopImageRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<ShopImage> find(long shopId, ShopImageKind kind) {
        return queryOne("SELECT * FROM shop_images WHERE shop_id = ? AND kind = ?",
                rs -> new ShopImage(rs.getLong("shop_id"), kind, rs.getString("content_type"),
                        rs.getBytes("data"), instant(rs, "updated_at")), shopId, kind);
    }

    @Override
    public void save(ShopImage image) {
        update("""
                        INSERT INTO shop_images (shop_id, kind, content_type, data, byte_size, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE content_type = VALUES(content_type), data = VALUES(data),
                                                byte_size = VALUES(byte_size), updated_at = VALUES(updated_at)""",
                image.shopId(), image.kind(), image.contentType(), image.data(), image.data().length,
                image.updatedAt());
    }

    @Override
    public void delete(long shopId, ShopImageKind kind) {
        update("DELETE FROM shop_images WHERE shop_id = ? AND kind = ?", shopId, kind);
    }
}
