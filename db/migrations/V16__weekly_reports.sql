-- V16: weekly report e-mail for sellers. Every Monday each approved shop gets last week's summary (orders, sales,
-- commission, food rescued). seller_weekly_reports records which week was sent to which shop, so a restart or a
-- second server never sends the same week twice; shops.weekly_report_email lets a seller turn the e-mail off.
-- Additive and safe to run more than once: one new table and one new column (added only when missing); no existing
-- row changes (every shop starts with the e-mail on).
USE sheshbazar;

CREATE TABLE IF NOT EXISTS seller_weekly_reports (
    shop_id     BIGINT NOT NULL,
    week_start  DATE NOT NULL,            -- Monday of the reported week, Bangladesh time
    sent_at     DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, week_start),
    CONSTRAINT fk_weekly_reports_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE shops ADD COLUMN weekly_report_email BOOLEAN NOT NULL DEFAULT TRUE AFTER closes_at', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'shops' AND COLUMN_NAME = 'weekly_report_email');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
