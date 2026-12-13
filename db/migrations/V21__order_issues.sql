-- V21: a customer reports a problem with a collected order. The shop answers first; if that does not solve it, the
-- admin decides. Only cases the admin decides against the shop lower its trust score.
-- Additive and safe to run more than once: one new table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS order_issues (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id       BIGINT NOT NULL,
    shop_id        BIGINT NOT NULL,
    customer_id    BIGINT NOT NULL,
    kind           ENUM('QUALITY','EXPIRED','MISSING','WRONG_ITEM','OTHER') NOT NULL,
    details        VARCHAR(500) NOT NULL,
    photo          MEDIUMBLOB NULL,
    photo_type     VARCHAR(30) NULL,
    status         ENUM('OPEN','ANSWERED','ESCALATED','RESOLVED','UPHELD','DISMISSED') NOT NULL DEFAULT 'OPEN',
    offer          ENUM('REFUND','REPLACEMENT','EXPLANATION') NULL,  -- what the shop offered
    reply          VARCHAR(500) NULL,
    admin_note     VARCHAR(500) NULL,
    created_at     DATETIME(3) NOT NULL,
    replied_at     DATETIME(3) NULL,
    closed_at      DATETIME(3) NULL,
    UNIQUE KEY uk_order_issues_order (order_id),                     -- one case per order
    KEY idx_order_issues_shop (shop_id, status),
    KEY idx_order_issues_status (status, created_at),
    CONSTRAINT fk_order_issues_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_issues_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_issues_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
