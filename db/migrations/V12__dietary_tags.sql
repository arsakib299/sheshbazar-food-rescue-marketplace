-- V12: dietary tags (vegetarian, vegan, halal) and contained allergens on products, deals and daily boxes, stored as
-- a comma-separated list of tag names (e.g. "VEGETARIAN,MILK") and searched with FIND_IN_SET.
-- Additive and safe to run more than once: one nullable column per table (one ADD COLUMN per ALTER for TiDB),
-- each added only when missing; no existing row changes (NULL = nothing stated).
USE sheshbazar;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE products ADD COLUMN dietary_tags VARCHAR(120) NULL AFTER description', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'dietary_tags');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE listings ADD COLUMN dietary_tags VARCHAR(120) NULL AFTER description', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'listings' AND COLUMN_NAME = 'dietary_tags');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE box_schedules ADD COLUMN dietary_tags VARCHAR(120) NULL AFTER description', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'box_schedules' AND COLUMN_NAME = 'dietary_tags');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
