-- V2: popular pickup zones, zone locality text, and the Daffodil International University campus zone.
-- For databases created before this change (local installs and existing Docker volumes).
-- Non-destructive and safe to run more than once: adds two columns and one zone; no data is deleted.
USE sheshbazar;

SET @has_locality = (SELECT COUNT(*) FROM information_schema.COLUMNS
                     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'zones' AND COLUMN_NAME = 'locality');
SET @sql = IF(@has_locality = 0, 'ALTER TABLE zones ADD COLUMN locality VARCHAR(150) NULL AFTER district', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_popular = (SELECT COUNT(*) FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'zones' AND COLUMN_NAME = 'popular');
SET @sql = IF(@has_popular = 0, 'ALTER TABLE zones ADD COLUMN popular BOOLEAN NOT NULL DEFAULT FALSE AFTER lon', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Coordinates: OpenStreetMap way 587828519 (Daffodil International University), via Nominatim.
INSERT INTO zones (name, name_bn, type, district, locality, lat, lon, popular)
SELECT 'Daffodil International University', 'ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি', 'CAMPUS', 'Dhaka',
       'Daffodil Smart City, Birulia, Savar', 23.879092, 90.321482, TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM zones WHERE name = 'Daffodil International University');

UPDATE zones SET popular = TRUE WHERE name IN ('Daffodil International University', 'Dhaka University - TSC Gate');
