-- V18: "how was your food?" prompts and the new-shop checklist.
-- orders.review_prompted_at: a few hours after a customer collects an order they get one notification asking for a
--   rating; the column records that it was sent, so a restart or a second server never sends it twice.
-- shops.poster_opened_at: when the seller first opened their printable QR poster (one step of the getting-started
--   checklist on the seller dashboard).
-- Additive and safe to run more than once: two nullable columns (each added only when missing); no existing row
-- changes (NULL = not yet).
USE sheshbazar;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE orders ADD COLUMN review_prompted_at DATETIME(3) NULL AFTER pickup_reminded_at', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'review_prompted_at');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE shops ADD COLUMN poster_opened_at DATETIME(3) NULL AFTER weekly_report_email', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'shops' AND COLUMN_NAME = 'poster_opened_at');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
