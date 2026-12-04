-- V8: commission settlement. Sellers pay the month's commission to the platform (arranged with the admin: bKash,
-- cash, bank...); the admin records each payment here. One row per shop and month; recording again replaces the
-- amount (e.g. after more orders were completed that month).
-- Additive and safe to run more than once: creates one table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS commission_payments (
    shop_id      BIGINT NOT NULL,
    period       CHAR(7) NOT NULL,            -- yyyy-MM, Bangladesh time
    amount       DECIMAL(10,2) NOT NULL,
    paid_at      DATETIME(3) NOT NULL,
    recorded_by  BIGINT NOT NULL,
    note         VARCHAR(200) NULL,
    PRIMARY KEY (shop_id, period),
    CONSTRAINT fk_commission_payments_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_commission_payments_admin FOREIGN KEY (recorded_by) REFERENCES users(id)
) ENGINE=InnoDB;
