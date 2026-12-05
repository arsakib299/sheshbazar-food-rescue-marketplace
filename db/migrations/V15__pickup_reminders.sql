-- V15: "your pickup ends soon" reminders. A confirmed order gets one reminder about 30 minutes before its pickup
-- window ends; pickup_reminded_at records that it was sent, so a restart or a second server never sends it twice.
-- Additive and safe to run more than once: one nullable column (added only when missing); no existing row changes
-- (NULL = no reminder sent yet).
USE sheshbazar;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE orders ADD COLUMN pickup_reminded_at DATETIME(3) NULL AFTER completed_at', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'pickup_reminded_at');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
