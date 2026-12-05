-- V9: favourite shops and new-deal alerts. A customer can save shops; when a saved shop lists a new deal they get a
-- notification and (unless they opted out) an e-mail, at most one per shop every few hours.
-- Additive and safe to run more than once: creates two tables; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS favourite_shops (
    customer_id       BIGINT NOT NULL,
    shop_id           BIGINT NOT NULL,
    created_at        DATETIME(3) NOT NULL,
    last_notified_at  DATETIME(3) NULL,
    PRIMARY KEY (customer_id, shop_id),
    KEY idx_favourite_shops_shop (shop_id),
    CONSTRAINT fk_favourite_shops_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_favourite_shops_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Customers who turned off new-deal e-mails (in-app notifications still arrive).
CREATE TABLE IF NOT EXISTS deal_email_optouts (
    customer_id  BIGINT PRIMARY KEY,
    created_at   DATETIME(3) NOT NULL,
    CONSTRAINT fk_deal_email_optouts_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
