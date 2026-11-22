-- V3: demo shops around Daffodil International University (Daffodil Smart City, Birulia, Savar).
-- Additive and repeatable: never updates or deletes existing rows. Requires V2 (the DIU zone).
--   * Sellers, shops and products are created once (matched by e-mail / shop / product name).
--   * Batches are numbered by the UTC date of the run, so running it again on the same day adds nothing,
--     and running it on a later day adds a fresh day's batches and listings (old ones simply expire).
-- All demo shops have "(Demo)" in their name and demo.* e-mail addresses. Their development password is in the
-- git-ignored DEMO_CREDENTIALS.local.md (never published here; production uses different passwords).
-- Shop coordinates are real OpenStreetMap points near the campus (Paragram - Khagan Bazar road, Sapphire Resort Road,
-- Khagan Bazar, Akran Bazar); expiry times are relative to the moment this file runs.
USE sheshbazar;
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
SET @now = UTC_TIMESTAMP(3);
SET @listed = @now - INTERVAL 30 MINUTE;
SET @day = DATE_FORMAT(@now, '%y%m%d');
SET @diu = (SELECT id FROM zones WHERE name = 'Daffodil International University');
SET @buffer = COALESCE((SELECT CAST(v AS UNSIGNED) FROM settings WHERE k = 'stop_selling_buffer_minutes'), 30);
SET @admin = (SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1);

-- ---------------- Smart City Bakery (Demo) ----------------
INSERT INTO users (role, full_name, email, mobile, password_hash, mobile_verified, active, created_at)
SELECT 'SELLER', 'Demo Seller - Smart City Bakery', 'demo.smartcitybakery@sheshbazar.test', '01711000101', 'pbkdf2$210000$Ut51haMd6jOUywkFsLVulQ==$SayiWfVeI6NHZ+TCoyEe60FHVYqIC0HRVA0izmuihU0=', TRUE, TRUE, @now FROM DUAL
WHERE @diu IS NOT NULL AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'demo.smartcitybakery@sheshbazar.test');
SET @u = (SELECT id FROM users WHERE email = 'demo.smartcitybakery@sheshbazar.test');
INSERT IGNORE INTO sellers (user_id, status, admin_note, status_changed_at, alert_thresholds)
SELECT @u, 'VERIFIED', 'Demo shop for the DIU area', @now, '72,24,12,6' FROM DUAL WHERE @u IS NOT NULL;
INSERT INTO shops (seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at)
SELECT @u, 'Smart City Bakery (Demo)', 'BAKERY', 'Paragram - Khagan Bazar Road, near DIU, Ashulia', 'Dhaka', 'Dhaka', 'Birulia', @diu, 23.875084, 90.321414, @now FROM DUAL
WHERE @u IS NOT NULL AND NOT EXISTS (SELECT 1 FROM shops WHERE seller_id = @u);
SET @shop = (SELECT id FROM shops WHERE seller_id = @u);
INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at)
SELECT @admin, 'SELLER_APPROVE', 'SELLER', @u, 'Demo shop for the DIU area (migration V3).', @now FROM DUAL
WHERE @u IS NOT NULL AND @admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM audit_log WHERE target_type = 'SELLER' AND target_id = @u AND action = 'SELLER_APPROVE');
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Chicken Patty', 'Puff pastry with spiced chicken, baked this morning.', 'BAKERY', 'BAKERY', '1 piece', 50.00, 25.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Chicken Patty');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Chicken Patty');
SET @exp = @now + INTERVAL 240 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-B1-', @day), 14, 14, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-B1-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Chicken Patty', 'Puff pastry with spiced chicken, baked this morning.', 'BAKERY', 'BAKERY', 50.00, 25.00, 'PERCENT', 40.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 40.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Vegetable Sandwich', 'Fresh bread with egg, cucumber and mayo.', 'MEALS', 'BAKERY', '1 sandwich', 80.00, 45.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Vegetable Sandwich');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Vegetable Sandwich');
SET @exp = @now + INTERVAL 360 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-B2-', @day), 8, 8, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-B2-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Vegetable Sandwich', 'Fresh bread with egg, cucumber and mayo.', 'MEALS', 'BAKERY', 80.00, 45.00, 'NONE', 0.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Butter Cookies (250 g)', 'Crispy butter cookies.', 'BAKERY', 'BAKERY', '250 g', 150.00, 100.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Butter Cookies (250 g)');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Butter Cookies (250 g)');
SET @exp = @now + INTERVAL 2400 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-B3-', @day), 10, 10, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-B3-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Butter Cookies (250 g)', 'Crispy butter cookies.', 'BAKERY', 'BAKERY', 150.00, 100.00, 'PERCENT', 20.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 20.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Chocolate Muffin', 'Moist chocolate muffin.', 'BAKERY', 'BAKERY', '1 piece', 60.00, 35.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Chocolate Muffin');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Chocolate Muffin');
SET @exp = @now + INTERVAL 1200 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-B4-', @day), 12, 12, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-B4-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Chocolate Muffin', 'Moist chocolate muffin.', 'BAKERY', 'BAKERY', 60.00, 35.00, 'FIXED', 15.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'FIXED', 15.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);

-- ---------------- Campus Bites Kitchen (Demo) ----------------
INSERT INTO users (role, full_name, email, mobile, password_hash, mobile_verified, active, created_at)
SELECT 'SELLER', 'Demo Seller - Campus Bites Kitchen', 'demo.campusbites@sheshbazar.test', '01711000102', 'pbkdf2$210000$Ut51haMd6jOUywkFsLVulQ==$SayiWfVeI6NHZ+TCoyEe60FHVYqIC0HRVA0izmuihU0=', TRUE, TRUE, @now FROM DUAL
WHERE @diu IS NOT NULL AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'demo.campusbites@sheshbazar.test');
SET @u = (SELECT id FROM users WHERE email = 'demo.campusbites@sheshbazar.test');
INSERT IGNORE INTO sellers (user_id, status, admin_note, status_changed_at, alert_thresholds)
SELECT @u, 'VERIFIED', 'Demo shop for the DIU area', @now, '72,24,12,6' FROM DUAL WHERE @u IS NOT NULL;
INSERT INTO shops (seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at)
SELECT @u, 'Campus Bites Kitchen (Demo)', 'RESTAURANT', 'Sapphire Resort Road, Daffodil Smart City side, Ashulia', 'Dhaka', 'Dhaka', 'Ashulia', @diu, 23.883000, 90.324000, @now FROM DUAL
WHERE @u IS NOT NULL AND NOT EXISTS (SELECT 1 FROM shops WHERE seller_id = @u);
SET @shop = (SELECT id FROM shops WHERE seller_id = @u);
INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at)
SELECT @admin, 'SELLER_APPROVE', 'SELLER', @u, 'Demo shop for the DIU area (migration V3).', @now FROM DUAL
WHERE @u IS NOT NULL AND @admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM audit_log WHERE target_type = 'SELLER' AND target_id = @u AND action = 'SELLER_APPROVE');
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Chicken Khichuri', 'Moong dal khichuri with chicken curry.', 'MEALS', 'COOKED', '1 bowl', 140.00, 75.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Chicken Khichuri');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Chicken Khichuri');
SET @exp = @now + INTERVAL 300 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-K1-', @day), 10, 10, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-K1-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(60, @buffer) MINUTE, @listed + INTERVAL 720 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Chicken Khichuri', 'Moong dal khichuri with chicken curry.', 'MEALS', 'COOKED', 140.00, 75.00, 'PERCENT', 40.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 40.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Beef Tehari', 'Old Dhaka style tehari.', 'MEALS', 'COOKED', '1 plate', 170.00, 95.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Beef Tehari');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Beef Tehari');
SET @exp = @now + INTERVAL 180 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-K2-', @day), 6, 6, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-K2-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(60, @buffer) MINUTE, @listed + INTERVAL 720 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Beef Tehari', 'Old Dhaka style tehari.', 'MEALS', 'COOKED', 170.00, 95.00, 'PERCENT', 50.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 50.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Egg Fried Rice', 'Fried rice with egg and vegetables.', 'MEALS', 'COOKED', '1 plate', 120.00, 65.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Egg Fried Rice');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Egg Fried Rice');
SET @exp = @now + INTERVAL 420 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-K3-', @day), 9, 9, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-K3-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(60, @buffer) MINUTE, @listed + INTERVAL 720 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Egg Fried Rice', 'Fried rice with egg and vegetables.', 'MEALS', 'COOKED', 120.00, 65.00, 'NONE', 0.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Singara (4 pcs)', 'Potato singara, fried this afternoon.', 'SNACKS', 'COOKED', '4 pcs', 40.00, 20.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Singara (4 pcs)');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Singara (4 pcs)');
SET @exp = @now + INTERVAL 240 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-K4-', @day), 20, 20, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-K4-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(60, @buffer) MINUTE, @listed + INTERVAL 720 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Singara (4 pcs)', 'Potato singara, fried this afternoon.', 'SNACKS', 'COOKED', 40.00, 20.00, 'FIXED', 10.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'FIXED', 10.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);

-- ---------------- Khagan Bazar Fresh Grocery (Demo) ----------------
INSERT INTO users (role, full_name, email, mobile, password_hash, mobile_verified, active, created_at)
SELECT 'SELLER', 'Demo Seller - Khagan Bazar Fresh Grocery', 'demo.khaganfresh@sheshbazar.test', '01711000103', 'pbkdf2$210000$Ut51haMd6jOUywkFsLVulQ==$SayiWfVeI6NHZ+TCoyEe60FHVYqIC0HRVA0izmuihU0=', TRUE, TRUE, @now FROM DUAL
WHERE @diu IS NOT NULL AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'demo.khaganfresh@sheshbazar.test');
SET @u = (SELECT id FROM users WHERE email = 'demo.khaganfresh@sheshbazar.test');
INSERT IGNORE INTO sellers (user_id, status, admin_note, status_changed_at, alert_thresholds)
SELECT @u, 'VERIFIED', 'Demo shop for the DIU area', @now, '72,24,12,6' FROM DUAL WHERE @u IS NOT NULL;
INSERT INTO shops (seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at)
SELECT @u, 'Khagan Bazar Fresh Grocery (Demo)', 'GROCERY', 'Khagan Bazar, near Khagan Bazar Jame Mosque, Savar', 'Dhaka', 'Dhaka', 'Khagan', @diu, 23.875514, 90.311711, @now FROM DUAL
WHERE @u IS NOT NULL AND NOT EXISTS (SELECT 1 FROM shops WHERE seller_id = @u);
SET @shop = (SELECT id FROM shops WHERE seller_id = @u);
INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at)
SELECT @admin, 'SELLER_APPROVE', 'SELLER', @u, 'Demo shop for the DIU area (migration V3).', @now FROM DUAL
WHERE @u IS NOT NULL AND @admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM audit_log WHERE target_type = 'SELLER' AND target_id = @u AND action = 'SELLER_APPROVE');
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Fresh Milk 1 L', 'Pasteurised cow milk.', 'DAIRY', 'PACKAGED', '1 litre', 95.00, 70.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Fresh Milk 1 L');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Fresh Milk 1 L');
SET @exp = @now + INTERVAL 1080 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-G1-', @day), 12, 12, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-G1-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(0, @buffer) MINUTE, @listed + INTERVAL 43200 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Fresh Milk 1 L', 'Pasteurised cow milk.', 'DAIRY', 'PACKAGED', 95.00, 70.00, 'PERCENT', 30.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 30.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Bananas (12 pcs)', 'Ripe sagor bananas.', 'PRODUCE', 'PRODUCE', '12 pcs', 90.00, 55.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Bananas (12 pcs)');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Bananas (12 pcs)');
SET @exp = @now + INTERVAL 720 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-G2-', @day), 8, 8, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-G2-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 7200 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Bananas (12 pcs)', 'Ripe sagor bananas.', 'PRODUCE', 'PRODUCE', 90.00, 55.00, 'PERCENT', 30.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 30.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Plain Yogurt 500 g', 'Unsweetened set yogurt.', 'DAIRY', 'PACKAGED', '500 g', 110.00, 75.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Plain Yogurt 500 g');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Plain Yogurt 500 g');
SET @exp = @now + INTERVAL 2880 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-G3-', @day), 7, 7, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-G3-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(0, @buffer) MINUTE, @listed + INTERVAL 43200 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Plain Yogurt 500 g', 'Unsweetened set yogurt.', 'DAIRY', 'PACKAGED', 110.00, 75.00, 'NONE', 0.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Tomatoes 1 kg', 'Local tomatoes, best used soon.', 'PRODUCE', 'PRODUCE', '1 kg', 70.00, 40.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Tomatoes 1 kg');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Tomatoes 1 kg');
SET @exp = @now + INTERVAL 1800 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-G4-', @day), 10, 10, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-G4-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 7200 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Tomatoes 1 kg', 'Local tomatoes, best used soon.', 'PRODUCE', 'PRODUCE', 70.00, 40.00, 'PERCENT', 20.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 20.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);

-- ---------------- Akran Bazar Mishti Ghar (Demo) ----------------
INSERT INTO users (role, full_name, email, mobile, password_hash, mobile_verified, active, created_at)
SELECT 'SELLER', 'Demo Seller - Akran Bazar Mishti Ghar', 'demo.akranmishti@sheshbazar.test', '01711000104', 'pbkdf2$210000$Ut51haMd6jOUywkFsLVulQ==$SayiWfVeI6NHZ+TCoyEe60FHVYqIC0HRVA0izmuihU0=', TRUE, TRUE, @now FROM DUAL
WHERE @diu IS NOT NULL AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'demo.akranmishti@sheshbazar.test');
SET @u = (SELECT id FROM users WHERE email = 'demo.akranmishti@sheshbazar.test');
INSERT IGNORE INTO sellers (user_id, status, admin_note, status_changed_at, alert_thresholds)
SELECT @u, 'VERIFIED', 'Demo shop for the DIU area', @now, '72,24,12,6' FROM DUAL WHERE @u IS NOT NULL;
INSERT INTO shops (seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at)
SELECT @u, 'Akran Bazar Mishti Ghar (Demo)', 'SWEET_SHOP', 'Akran Bazar, Birulia-Akran Road, Savar', 'Dhaka', 'Dhaka', 'Akran', @diu, 23.857598, 90.312144, @now FROM DUAL
WHERE @u IS NOT NULL AND NOT EXISTS (SELECT 1 FROM shops WHERE seller_id = @u);
SET @shop = (SELECT id FROM shops WHERE seller_id = @u);
INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at)
SELECT @admin, 'SELLER_APPROVE', 'SELLER', @u, 'Demo shop for the DIU area (migration V3).', @now FROM DUAL
WHERE @u IS NOT NULL AND @admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM audit_log WHERE target_type = 'SELLER' AND target_id = @u AND action = 'SELLER_APPROVE');
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Roshogolla (500 g)', 'Spongy chhana balls in light syrup.', 'SWEETS', 'BAKERY', '500 g', 220.00, 150.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Roshogolla (500 g)');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Roshogolla (500 g)');
SET @exp = @now + INTERVAL 1800 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-S1-', @day), 6, 6, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-S1-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Roshogolla (500 g)', 'Spongy chhana balls in light syrup.', 'SWEETS', 'BAKERY', 220.00, 150.00, 'PERCENT', 20.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 20.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Mishti Doi 500 g', 'Sweet yogurt in a clay pot.', 'SWEETS', 'BAKERY', '500 g', 170.00, 115.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Mishti Doi 500 g');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Mishti Doi 500 g');
SET @exp = @now + INTERVAL 960 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-S2-', @day), 8, 8, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-S2-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Mishti Doi 500 g', 'Sweet yogurt in a clay pot.', 'SWEETS', 'BAKERY', 170.00, 115.00, 'PERCENT', 30.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at)
SELECT l.id, 'CUSTOM', NULL, 'PERCENT', 30.00, @u, @now FROM listings l
WHERE l.batch_id = @b AND NOT EXISTS (SELECT 1 FROM discount_rules d WHERE d.listing_id = l.id);
INSERT INTO products (shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at)
SELECT @shop, 'Kalojam (500 g)', 'Dark fried milk sweets.', 'SWEETS', 'BAKERY', '500 g', 240.00, 160.00, TRUE, @now FROM DUAL
WHERE @shop IS NOT NULL AND NOT EXISTS (SELECT 1 FROM products WHERE shop_id = @shop AND name = 'Kalojam (500 g)');
SET @p = (SELECT id FROM products WHERE shop_id = @shop AND name = 'Kalojam (500 g)');
SET @exp = @now + INTERVAL 600 MINUTE;
INSERT IGNORE INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
SELECT @p, CONCAT('DIU-S3-', @day), 5, 5, @exp, 'ACTIVE', @now FROM DUAL WHERE @p IS NOT NULL;
SET @b = (SELECT id FROM batches WHERE product_id = @p AND batch_number = CONCAT('DIU-S3-', @day));
-- Use the stored expiry (the batch may come from an earlier, interrupted run) so pickup never ends after it.
SET @exp = (SELECT expiry_at FROM batches WHERE id = @b);
SET @until = LEAST(@exp - INTERVAL GREATEST(30, @buffer) MINUTE, @listed + INTERVAL 2880 MINUTE);
INSERT INTO listings (type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at)
SELECT 'SINGLE', @shop, @p, @b, 'Kalojam (500 g)', 'Dark fried milk sweets.', 'SWEETS', 'BAKERY', 240.00, 160.00, 'NONE', 0.00,
       @listed, LEAST(@until + INTERVAL 30 MINUTE, @now + INTERVAL 3 DAY), @listed, @until, 'ACTIVE', 0, @now FROM DUAL
WHERE @b IS NOT NULL AND @until > @now AND NOT EXISTS (SELECT 1 FROM listings WHERE batch_id = @b);

-- Summary of what exists after the run.
SELECT s.name AS demo_shop, COUNT(DISTINCT p.id) AS products,
       SUM(l.status = 'ACTIVE' AND l.sell_until > UTC_TIMESTAMP()) AS live_listings
FROM shops s LEFT JOIN products p ON p.shop_id = s.id LEFT JOIN listings l ON l.product_id = p.id
WHERE s.name LIKE '%(Demo)' GROUP BY s.id, s.name ORDER BY s.id;
