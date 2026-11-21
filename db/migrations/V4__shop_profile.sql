-- V4: seller shop profile (opening hours, logo and cover photo).
-- Additive and safe to run more than once: adds two nullable columns and one table; no existing row changes.
USE sheshbazar;

SET @has_opens = (SELECT COUNT(*) FROM information_schema.COLUMNS
                  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'shops' AND COLUMN_NAME = 'opens_at');
SET @sql = IF(@has_opens = 0, 'ALTER TABLE shops ADD COLUMN opens_at TIME NULL AFTER lon, ADD COLUMN closes_at TIME NULL AFTER opens_at', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Images are stored in the database so they are part of every backup and work the same in Docker.
-- They are validated, resized and re-encoded by the application before they are saved.
CREATE TABLE IF NOT EXISTS shop_images (
    shop_id       BIGINT NOT NULL,
    kind          ENUM('LOGO','COVER') NOT NULL,
    content_type  VARCHAR(30) NOT NULL,
    data          MEDIUMBLOB NOT NULL,
    byte_size     INT NOT NULL,
    updated_at    DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, kind),
    CONSTRAINT fk_shop_images_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT chk_shop_images_size CHECK (byte_size > 0 AND byte_size <= 2097152)
) ENGINE=InnoDB;
