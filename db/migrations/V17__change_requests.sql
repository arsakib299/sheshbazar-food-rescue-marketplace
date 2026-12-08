-- V17: admin approval for changes to a verified shop's name and category and to a product's details.
-- The seller's edit is stored here and goes live only when an admin approves it; the seller can add an optional
-- note for the admin. Old and new values are kept (one "field=value" line each, values URL-encoded), so the review
-- page and the history show exactly what changed.
-- Additive and safe to run more than once: one new table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS change_requests (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    kind        ENUM('SHOP','PRODUCT') NOT NULL,
    shop_id     BIGINT NOT NULL,
    product_id  BIGINT NULL,
    seller_id   BIGINT NOT NULL,
    old_values  TEXT NOT NULL,
    new_values  TEXT NOT NULL,
    note        VARCHAR(500) NULL,         -- optional message from the seller to the admin
    status      ENUM('PENDING','APPROVED','REJECTED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    admin_note  VARCHAR(300) NULL,         -- optional reason when rejected
    created_at  DATETIME(3) NOT NULL,
    decided_at  DATETIME(3) NULL,
    decided_by  BIGINT NULL,
    KEY idx_change_requests_status (status, created_at),
    KEY idx_change_requests_shop (shop_id, status),
    CONSTRAINT fk_change_requests_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_change_requests_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB;
