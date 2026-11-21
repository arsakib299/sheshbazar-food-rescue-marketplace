-- V5: optional product photos.
-- Additive and safe to run more than once: creates one table; no existing row changes.
USE sheshbazar;

-- One photo per product, validated, resized and re-encoded by the application before it is saved.
-- source_url / credit / license are filled only for imported freely licensed photos (attribution);
-- a seller's own upload leaves them empty.
CREATE TABLE IF NOT EXISTS product_images (
    product_id    BIGINT NOT NULL,
    content_type  VARCHAR(30) NOT NULL,
    data          MEDIUMBLOB NOT NULL,
    byte_size     INT NOT NULL,
    source_url    VARCHAR(500) NULL,
    credit        VARCHAR(300) NULL,
    license       VARCHAR(80) NULL,
    license_url   VARCHAR(300) NULL,
    updated_at    DATETIME(3) NOT NULL,
    PRIMARY KEY (product_id),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT chk_product_images_size CHECK (byte_size > 0 AND byte_size <= 2097152)
) ENGINE=InnoDB;
