package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.ProductImage;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ProductImageRepository;

import java.util.Optional;

public class JdbcProductImageRepository extends JdbcSupport implements ProductImageRepository {
    private static final String COLUMNS =
            "product_id, content_type, data, byte_size, source_url, credit, license, license_url, updated_at";

    public JdbcProductImageRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<ProductImage> find(long productId) {
        return queryOne("SELECT * FROM product_images WHERE product_id = ?",
                rs -> new ProductImage(rs.getLong("product_id"), rs.getString("content_type"), rs.getBytes("data"),
                        instant(rs, "updated_at"), rs.getString("source_url"), rs.getString("credit"),
                        rs.getString("license"), rs.getString("license_url")), productId);
    }

    @Override
    public void save(ProductImage i) {
        update("INSERT INTO product_images (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)" + """
                         ON DUPLICATE KEY UPDATE content_type = VALUES(content_type), data = VALUES(data),
                            byte_size = VALUES(byte_size), source_url = VALUES(source_url), credit = VALUES(credit),
                            license = VALUES(license), license_url = VALUES(license_url), updated_at = VALUES(updated_at)""",
                args(i));
    }

    @Override
    public boolean saveIfAbsent(ProductImage i) {
        return update("INSERT IGNORE INTO product_images (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                args(i)) == 1;
    }

    @Override
    public void delete(long productId) {
        update("DELETE FROM product_images WHERE product_id = ?", productId);
    }

    private static Object[] args(ProductImage i) {
        return new Object[]{i.productId(), i.contentType(), i.data(), i.data().length, i.sourceUrl(), i.credit(),
                i.license(), i.licenseUrl(), i.updatedAt()};
    }
}
