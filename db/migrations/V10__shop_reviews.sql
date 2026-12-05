-- V10: ratings and reviews. Only a customer who collected an order can rate it (1 to 5 stars, optional comment),
-- once per order, so every review comes from a real pickup.
-- Additive and safe to run more than once: creates one table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS shop_reviews (
    order_id     BIGINT PRIMARY KEY,
    shop_id      BIGINT NOT NULL,
    customer_id  BIGINT NOT NULL,
    rating       TINYINT NOT NULL,
    comment      VARCHAR(300) NULL,
    created_at   DATETIME(3) NOT NULL,
    KEY idx_shop_reviews_shop (shop_id, created_at),
    CONSTRAINT fk_shop_reviews_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_shop_reviews_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_shop_reviews_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_shop_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;
