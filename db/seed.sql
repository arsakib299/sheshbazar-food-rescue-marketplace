-- SheshBazar seed data (DEVELOPMENT ONLY). Re-run any time to reset the demo; times are relative to load time.
USE sheshbazar;
SET @now = UTC_TIMESTAMP(3);
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE shop_images;
TRUNCATE TABLE product_images;
TRUNCATE TABLE saved_locations;
TRUNCATE TABLE audit_log;
TRUNCATE TABLE reports;
TRUNCATE TABLE alert_log;
TRUNCATE TABLE notifications;
TRUNCATE TABLE order_items;
TRUNCATE TABLE orders;
TRUNCATE TABLE discount_rules;
TRUNCATE TABLE listings;
TRUNCATE TABLE batches;
TRUNCATE TABLE products;
TRUNCATE TABLE shops;
TRUNCATE TABLE zones;
TRUNCATE TABLE sellers;
TRUNCATE TABLE customers;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;
UPDATE settings SET v = '0' WHERE k = 'clock.offset.seconds';

INSERT INTO zones (id, name, name_bn, type, district, lat, lon) VALUES
(1, 'Dhaka University - TSC Gate', 'ঢাকা বিশ্ববিদ্যালয় - টিএসসি গেট', 'CAMPUS', 'Dhaka', 23.732000, 90.395700),
(2, 'New Market', 'নিউ মার্কেট', 'MARKET', 'Dhaka', 23.733500, 90.384600),
(3, 'Karwan Bazar', 'কারওয়ান বাজার', 'MARKET', 'Dhaka', 23.750900, 90.393500),
(4, 'Dhanmondi 27', 'ধানমন্ডি ২৭', 'NEIGHBOURHOOD', 'Dhaka', 23.756100, 90.374000),
(5, 'Mohammadpur Town Hall', 'মোহাম্মদপুর টাউন হল', 'MARKET', 'Dhaka', 23.759000, 90.359600),
(6, 'Mirpur 10', 'মিরপুর ১০', 'NEIGHBOURHOOD', 'Dhaka', 23.806900, 90.368700),
(7, 'Gulshan 1', 'গুলশান ১', 'NEIGHBOURHOOD', 'Dhaka', 23.780600, 90.416300),
(8, 'Uttara Sector 7', 'উত্তরা সেক্টর ৭', 'NEIGHBOURHOOD', 'Dhaka', 23.869300, 90.396700);
-- Daffodil International University: coordinates from OpenStreetMap way 587828519 (Nominatim).
INSERT INTO zones (id, name, name_bn, type, district, locality, lat, lon, popular) VALUES
(9, 'Daffodil International University', 'ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি', 'CAMPUS', 'Dhaka', 'Daffodil Smart City, Birulia, Savar', 23.879092, 90.321482, TRUE);
UPDATE zones SET popular = TRUE WHERE id = 1;

INSERT INTO users (id, role, full_name, email, mobile, password_hash, mobile_verified, active, created_at) VALUES
(1, 'ADMIN', 'Platform Admin', 'sakib@sheshbazar.test', '01700000000', 'pbkdf2$210000$1VtYFX0zkNU3Qkfv5R+0gQ==$Qkr76mnhEwq6kCrbEThNP2tEzzSYa4cfJWV1IrekWe0=', TRUE, TRUE, @now - INTERVAL 43200 MINUTE),
(2, 'SELLER', 'Rafiq Hasan', 'seller@sheshbazar.test', '01711000001', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(3, 'SELLER', 'Shirin Akter', 'shirin@sheshbazar.test', '01711000002', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(4, 'SELLER', 'Tanvir Ahmed', 'tanvir@sheshbazar.test', '01711000003', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(5, 'SELLER', 'Kamal Uddin', 'kamal@sheshbazar.test', '01711000004', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(6, 'SELLER', 'Nasima Begum', 'nasima@sheshbazar.test', '01711000005', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(7, 'SELLER', 'Jahid Islam', 'jahid@sheshbazar.test', '01711000006', 'pbkdf2$210000$5YAlCKlXFKDU8UP0CfffYw==$YcO3aIiuBlcf86DP2e3cUzdVumFdgjozqpgS+fyeIfs=', TRUE, TRUE, @now - INTERVAL 28800 MINUTE),
(8, 'CUSTOMER', 'Ayesha Siddiqua', 'customer@sheshbazar.test', '01811000001', 'pbkdf2$210000$lVLXgm/RpuJ6MZk3QQ7SAw==$WMDc808Sy1BNNNR/53XeXrF1JvXy1elTgKwvc5lcnOo=', TRUE, TRUE, @now - INTERVAL 14400 MINUTE),
(9, 'CUSTOMER', 'Nafis Rahman', 'nafis@sheshbazar.test', '01811000002', 'pbkdf2$210000$lVLXgm/RpuJ6MZk3QQ7SAw==$WMDc808Sy1BNNNR/53XeXrF1JvXy1elTgKwvc5lcnOo=', TRUE, TRUE, @now - INTERVAL 14400 MINUTE),
(10, 'CUSTOMER', 'Sumaiya Islam', 'sumaiya@sheshbazar.test', '01811000003', 'pbkdf2$210000$lVLXgm/RpuJ6MZk3QQ7SAw==$WMDc808Sy1BNNNR/53XeXrF1JvXy1elTgKwvc5lcnOo=', TRUE, TRUE, @now - INTERVAL 14400 MINUTE),
(11, 'CUSTOMER', 'Arif Hossain', 'arif@sheshbazar.test', '01811000004', 'pbkdf2$210000$lVLXgm/RpuJ6MZk3QQ7SAw==$WMDc808Sy1BNNNR/53XeXrF1JvXy1elTgKwvc5lcnOo=', TRUE, TRUE, @now - INTERVAL 14400 MINUTE),
(12, 'CUSTOMER', 'Farhana Yasmin', 'farhana@sheshbazar.test', '01811000005', 'pbkdf2$210000$lVLXgm/RpuJ6MZk3QQ7SAw==$WMDc808Sy1BNNNR/53XeXrF1JvXy1elTgKwvc5lcnOo=', TRUE, TRUE, @now - INTERVAL 14400 MINUTE);
INSERT INTO sellers (user_id, status, admin_note, status_changed_at, alert_thresholds) VALUES
(2, 'VERIFIED', NULL, @now - INTERVAL 27360 MINUTE, '72,24,12,6'),
(3, 'VERIFIED', NULL, @now - INTERVAL 27360 MINUTE, '72,24,12,6'),
(4, 'VERIFIED', NULL, @now - INTERVAL 27360 MINUTE, '72,24,12,6'),
(5, 'VERIFIED', NULL, @now - INTERVAL 27360 MINUTE, '72,24,12,6'),
(6, 'VERIFIED', NULL, @now - INTERVAL 27360 MINUTE, '72,24,12,6'),
(7, 'PENDING', NULL, @now - INTERVAL 2880 MINUTE, '72,24,12,6');
INSERT INTO customers (user_id, no_show_count, cod_allowed) VALUES
(8, 0, TRUE),
(9, 0, TRUE),
(10, 1, TRUE),
(11, 0, TRUE),
(12, 3, FALSE);

INSERT INTO shops (id, seller_id, name, category, address, division, district, area, zone_id, lat, lon, created_at) VALUES
(1, 2, 'Golden Crust Bakery', 'BAKERY', 'House 12, Road 27 (old), Dhanmondi', 'Dhaka', 'Dhaka', 'Dhanmondi', 4, 23.755800, 90.374600, @now - INTERVAL 28800 MINUTE),
(2, 3, 'Nobanno Grocery', 'GROCERY', '14 Town Hall Market Road, Mohammadpur', 'Dhaka', 'Dhaka', 'Mohammadpur', 5, 23.759400, 90.360200, @now - INTERVAL 28800 MINUTE),
(3, 4, 'FreshMart Supermarket', 'SUPERMARKET', 'Plot 5, Gulshan Avenue, Gulshan 1', 'Dhaka', 'Dhaka', 'Gulshan', 7, 23.780100, 90.416900, @now - INTERVAL 28800 MINUTE),
(4, 5, 'Ruchi Kitchen', 'RESTAURANT', 'Near TSC, Dhaka University Area', 'Dhaka', 'Dhaka', 'Shahbag', 1, 23.731400, 90.396300, @now - INTERVAL 28800 MINUTE),
(5, 6, 'Moynamoti Sweets', 'SWEET_SHOP', 'Shop 31, New Market', 'Dhaka', 'Dhaka', 'New Market', 2, 23.733900, 90.383900, @now - INTERVAL 28800 MINUTE),
(6, 7, 'Bhai Bhai Store', 'LOCAL_SHOP', 'Section 10, Mirpur', 'Dhaka', 'Dhaka', 'Mirpur', 6, 23.807300, 90.368100, @now - INTERVAL 28800 MINUTE);

INSERT INTO products (id, shop_id, name, description, category, food_type, unit, original_price, floor_price, active, created_at) VALUES
(1, 1, 'Chicken Patty', 'Flaky puff pastry with spiced chicken filling.', 'BAKERY', 'BAKERY', '1 piece', 60.00, 30.00, TRUE, @now - INTERVAL 21600 MINUTE),
(2, 1, 'Butter Bun (4 pcs)', 'Soft milk buns baked this morning.', 'BAKERY', 'BAKERY', 'pack of 4', 80.00, 40.00, TRUE, @now - INTERVAL 21600 MINUTE),
(3, 1, 'Chocolate Pastry', 'Chocolate sponge with ganache.', 'BAKERY', 'BAKERY', '1 slice', 120.00, 70.00, TRUE, @now - INTERVAL 21600 MINUTE),
(4, 1, 'Whole Wheat Bread', '400 g sliced loaf.', 'BAKERY', 'BAKERY', '400 g', 90.00, 50.00, TRUE, @now - INTERVAL 21600 MINUTE),
(5, 1, 'Vegetable Puff', 'Mixed vegetable puff pastry.', 'BAKERY', 'BAKERY', '1 piece', 40.00, 20.00, TRUE, @now - INTERVAL 21600 MINUTE),
(6, 1, 'Fruit Cake Slice', 'Rich fruit cake, individually wrapped.', 'BAKERY', 'BAKERY', '1 slice', 70.00, 40.00, TRUE, @now - INTERVAL 21600 MINUTE),
(7, 2, 'Fresh Milk 1 L', 'Pasteurised cow milk.', 'DAIRY', 'PACKAGED', '1 litre', 100.00, 75.00, TRUE, @now - INTERVAL 21600 MINUTE),
(8, 2, 'Plain Yogurt 500 g', 'Unsweetened set yogurt.', 'DAIRY', 'PACKAGED', '500 g', 120.00, 80.00, TRUE, @now - INTERVAL 21600 MINUTE),
(9, 2, 'Brown Eggs (12 pcs)', 'Farm eggs, one dozen.', 'GROCERY', 'PRODUCE', '12 pcs', 160.00, 120.00, TRUE, @now - INTERVAL 21600 MINUTE),
(10, 2, 'Tomatoes 1 kg', 'Ripe local tomatoes, best used soon.', 'PRODUCE', 'PRODUCE', '1 kg', 80.00, 45.00, TRUE, @now - INTERVAL 21600 MINUTE),
(11, 2, 'Bananas (12 pcs)', 'Sagor bananas, fully ripe.', 'PRODUCE', 'PRODUCE', '12 pcs', 100.00, 60.00, TRUE, @now - INTERVAL 21600 MINUTE),
(12, 2, 'Instant Noodles 8-pack', 'Masala flavour family pack.', 'SNACKS', 'PACKAGED', '8 x 62 g', 160.00, 130.00, TRUE, @now - INTERVAL 21600 MINUTE),
(13, 3, 'Chicken Sandwich', 'Grilled chicken, lettuce and mayo on brown bread.', 'MEALS', 'COOKED', '1 sandwich', 180.00, 100.00, TRUE, @now - INTERVAL 21600 MINUTE),
(14, 3, 'Orange Juice 1 L', 'Chilled, no added sugar.', 'BEVERAGES', 'PACKAGED', '1 litre', 220.00, 160.00, TRUE, @now - INTERVAL 21600 MINUTE),
(15, 3, 'Cheddar Cheese 200 g', 'Mild cheddar block.', 'DAIRY', 'PACKAGED', '200 g', 450.00, 330.00, TRUE, @now - INTERVAL 21600 MINUTE),
(16, 3, 'Mixed Salad Bowl', 'Cucumber, carrot, lettuce and sweet corn.', 'PRODUCE', 'PRODUCE', '1 bowl', 250.00, 140.00, TRUE, @now - INTERVAL 21600 MINUTE),
(17, 3, 'Croissant (2 pcs)', 'Butter croissants from the in-store bakery.', 'BAKERY', 'BAKERY', 'pack of 2', 200.00, 120.00, TRUE, @now - INTERVAL 21600 MINUTE),
(18, 4, 'Chicken Biryani', 'Kacchi-style chicken biryani with egg.', 'MEALS', 'COOKED', '1 plate', 220.00, 120.00, TRUE, @now - INTERVAL 21600 MINUTE),
(19, 4, 'Beef Tehari', 'Old Dhaka style tehari.', 'MEALS', 'COOKED', '1 plate', 200.00, 110.00, TRUE, @now - INTERVAL 21600 MINUTE),
(20, 4, 'Vegetable Khichuri', 'Moong dal khichuri with mixed vegetables.', 'MEALS', 'COOKED', '1 bowl', 120.00, 60.00, TRUE, @now - INTERVAL 21600 MINUTE),
(21, 4, 'Chicken Roll', 'Paratha roll with chicken tikka.', 'MEALS', 'COOKED', '1 roll', 90.00, 50.00, TRUE, @now - INTERVAL 21600 MINUTE),
(22, 4, 'Shingara (4 pcs)', 'Potato shingara, fried this afternoon.', 'SNACKS', 'COOKED', '4 pcs', 40.00, 20.00, TRUE, @now - INTERVAL 21600 MINUTE),
(23, 5, 'Roshogolla 1 kg', 'Spongy chhana balls in light syrup.', 'SWEETS', 'BAKERY', '1 kg', 450.00, 300.00, TRUE, @now - INTERVAL 21600 MINUTE),
(24, 5, 'Kalojam 1 kg', 'Dark fried milk sweets.', 'SWEETS', 'BAKERY', '1 kg', 500.00, 330.00, TRUE, @now - INTERVAL 21600 MINUTE),
(25, 5, 'Mishti Doi 500 g', 'Sweet yogurt in a clay pot.', 'SWEETS', 'BAKERY', '500 g', 180.00, 120.00, TRUE, @now - INTERVAL 21600 MINUTE),
(26, 5, 'Sandesh (10 pcs)', 'Soft chhana sandesh box.', 'SWEETS', 'BAKERY', 'box of 10', 350.00, 240.00, TRUE, @now - INTERVAL 21600 MINUTE),
(27, 6, 'Puffed Rice (Muri) 500 g', 'Crispy muri.', 'SNACKS', 'PACKAGED', '500 g', 70.00, 50.00, TRUE, @now - INTERVAL 21600 MINUTE),
(28, 6, 'Masoor Dal 1 kg', 'Red lentils.', 'GROCERY', 'PACKAGED', '1 kg', 140.00, 110.00, TRUE, @now - INTERVAL 21600 MINUTE);
INSERT INTO batches (id, product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at) VALUES
(1, 1, 'B-1101', 12, 12, @now + INTERVAL 300 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(2, 1, 'B-1102', 18, 20, @now + INTERVAL 1800 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(3, 2, 'B-1201', 13, 15, @now + INTERVAL 1200 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(4, 3, 'B-1301', 8, 8, @now + INTERVAL 180 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(5, 4, 'B-1401', 10, 10, @now + INTERVAL 2640 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(6, 5, 'B-1501', 18, 18, @now + INTERVAL 420 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(7, 6, 'B-1601', 6, 6, @now + INTERVAL 3600 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(8, 7, 'B-2101', 14, 14, @now + INTERVAL 1200 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(9, 8, 'B-2201', 9, 9, @now + INTERVAL 3000 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(10, 9, 'B-2301', 10, 10, @now + INTERVAL 4200 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(11, 10, 'B-2401', 12, 12, @now + INTERVAL 1560 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(12, 11, 'B-2501', 7, 7, @now + INTERVAL 600 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(13, 12, 'B-2601', 20, 20, @now + INTERVAL 14400 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(14, 13, 'B-3101', 6, 6, @now + INTERVAL 240 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(15, 14, 'B-3201', 10, 10, @now + INTERVAL 3600 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(16, 15, 'B-3301', 5, 5, @now + INTERVAL 6000 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(17, 16, 'B-3401', 4, 4, @now + INTERVAL 480 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(18, 17, 'B-3501', 8, 8, @now + INTERVAL 1320 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(19, 18, 'B-4101', 9, 10, @now + INTERVAL 360 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(20, 19, 'B-4201', 8, 8, @now + INTERVAL 300 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(21, 20, 'B-4301', 12, 12, @now + INTERVAL 540 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(22, 21, 'B-4401', 15, 15, @now + INTERVAL 180 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(23, 22, 'B-4501', 20, 20, @now + INTERVAL 150 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(24, 23, 'B-5101', 6, 6, @now + INTERVAL 1800 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(25, 24, 'B-5201', 4, 5, @now + INTERVAL 960 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(26, 25, 'B-5301', 10, 10, @now + INTERVAL 2400 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(27, 26, 'B-5401', 4, 4, @now + INTERVAL 660 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(28, 27, 'B-6101', 20, 20, @now + INTERVAL 30000 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE),
(29, 28, 'B-6201', 15, 15, @now + INTERVAL 120000 MINUTE, 'ACTIVE', @now - INTERVAL 180 MINUTE);
INSERT INTO listings (id, type, shop_id, product_id, batch_id, title, description, category, food_type, original_price, floor_price,
    box_total, box_remaining, discount_type, discount_value, pickup_start, pickup_end, listed_at, sell_until, status, report_count, created_at) VALUES
(1, 'SINGLE', 1, 1, 1, 'Chicken Patty', 'Flaky puff pastry with spiced chicken filling.', 'BAKERY', 'BAKERY', 60.00, 30.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 300 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 270 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(2, 'SINGLE', 1, 1, 2, 'Chicken Patty', 'Flaky puff pastry with spiced chicken filling.', 'BAKERY', 'BAKERY', 60.00, 30.00, NULL, NULL, 'PERCENT', 20.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1800 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1770 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(3, 'SINGLE', 1, 2, 3, 'Butter Bun (4 pcs)', 'Soft milk buns baked this morning.', 'BAKERY', 'BAKERY', 80.00, 40.00, NULL, NULL, 'PERCENT', 30.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1200 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1170 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(4, 'SINGLE', 1, 3, 4, 'Chocolate Pastry', 'Chocolate sponge with ganache.', 'BAKERY', 'BAKERY', 120.00, 70.00, NULL, NULL, 'PERCENT', 40.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 180 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 150 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(5, 'SINGLE', 1, 4, 5, 'Whole Wheat Bread', '400 g sliced loaf.', 'BAKERY', 'BAKERY', 90.00, 50.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 2640 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 2610 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(6, 'SINGLE', 1, 5, 6, 'Vegetable Puff', 'Mixed vegetable puff pastry.', 'BAKERY', 'BAKERY', 40.00, 20.00, NULL, NULL, 'FIXED', 10.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 420 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 390 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(7, 'SINGLE', 2, 7, 8, 'Fresh Milk 1 L', 'Pasteurised cow milk.', 'DAIRY', 'PACKAGED', 100.00, 75.00, NULL, NULL, 'PERCENT', 30.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1200 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1170 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(8, 'SINGLE', 2, 8, 9, 'Plain Yogurt 500 g', 'Unsweetened set yogurt.', 'DAIRY', 'PACKAGED', 120.00, 80.00, NULL, NULL, 'PERCENT', 20.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 3000 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 2970 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(9, 'SINGLE', 2, 9, 10, 'Brown Eggs (12 pcs)', 'Farm eggs, one dozen.', 'GROCERY', 'PRODUCE', 160.00, 120.00, NULL, NULL, 'PERCENT', 10.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 4200 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 4170 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(10, 'SINGLE', 2, 10, 11, 'Tomatoes 1 kg', 'Ripe local tomatoes, best used soon.', 'PRODUCE', 'PRODUCE', 80.00, 45.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1560 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1530 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(11, 'SINGLE', 2, 11, 12, 'Bananas (12 pcs)', 'Sagor bananas, fully ripe.', 'PRODUCE', 'PRODUCE', 100.00, 60.00, NULL, NULL, 'PERCENT', 40.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 600 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 570 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(12, 'SINGLE', 2, 12, 13, 'Instant Noodles 8-pack', 'Masala flavour family pack.', 'SNACKS', 'PACKAGED', 160.00, 130.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 4320 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 14370 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(13, 'SINGLE', 3, 13, 14, 'Chicken Sandwich', 'Grilled chicken, lettuce and mayo on brown bread.', 'MEALS', 'COOKED', 180.00, 100.00, NULL, NULL, 'PERCENT', 50.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 210 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 180 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(14, 'SINGLE', 3, 14, 15, 'Orange Juice 1 L', 'Chilled, no added sugar.', 'BEVERAGES', 'PACKAGED', 220.00, 160.00, NULL, NULL, 'PERCENT', 10.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 3600 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 3570 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(15, 'SINGLE', 3, 15, 16, 'Cheddar Cheese 200 g', 'Mild cheddar block.', 'DAIRY', 'PACKAGED', 450.00, 330.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 4320 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 5970 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(16, 'SINGLE', 3, 16, 17, 'Mixed Salad Bowl', 'Cucumber, carrot, lettuce and sweet corn.', 'PRODUCE', 'PRODUCE', 250.00, 140.00, NULL, NULL, 'PERCENT', 40.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 480 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 450 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(17, 'SINGLE', 3, 17, 18, 'Croissant (2 pcs)', 'Butter croissants from the in-store bakery.', 'BAKERY', 'BAKERY', 200.00, 120.00, NULL, NULL, 'PERCENT', 30.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1320 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1290 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(18, 'SINGLE', 4, 18, 19, 'Chicken Biryani', 'Kacchi-style chicken biryani with egg.', 'MEALS', 'COOKED', 220.00, 120.00, NULL, NULL, 'PERCENT', 40.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 330 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 300 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(19, 'SINGLE', 4, 19, 20, 'Beef Tehari', 'Old Dhaka style tehari.', 'MEALS', 'COOKED', 200.00, 110.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 270 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 240 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(20, 'SINGLE', 4, 20, 21, 'Vegetable Khichuri', 'Moong dal khichuri with mixed vegetables.', 'MEALS', 'COOKED', 120.00, 60.00, NULL, NULL, 'PERCENT', 30.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 510 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 480 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(21, 'SINGLE', 4, 21, 22, 'Chicken Roll', 'Paratha roll with chicken tikka.', 'MEALS', 'COOKED', 90.00, 50.00, NULL, NULL, 'PERCENT', 50.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 150 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 120 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(22, 'SINGLE', 4, 22, 23, 'Shingara (4 pcs)', 'Potato shingara, fried this afternoon.', 'SNACKS', 'COOKED', 40.00, 20.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 120 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 90 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(23, 'SINGLE', 5, 23, 24, 'Roshogolla 1 kg', 'Spongy chhana balls in light syrup.', 'SWEETS', 'BAKERY', 450.00, 300.00, NULL, NULL, 'PERCENT', 20.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1800 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 1770 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(24, 'SINGLE', 5, 24, 25, 'Kalojam 1 kg', 'Dark fried milk sweets.', 'SWEETS', 'BAKERY', 500.00, 330.00, NULL, NULL, 'PERCENT', 30.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 960 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 930 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(25, 'SINGLE', 5, 25, 26, 'Mishti Doi 500 g', 'Sweet yogurt in a clay pot.', 'SWEETS', 'BAKERY', 180.00, 120.00, NULL, NULL, 'NONE', 0.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 2400 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 2370 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(26, 'SINGLE', 5, 26, 27, 'Sandesh (10 pcs)', 'Soft chhana sandesh box.', 'SWEETS', 'BAKERY', 350.00, 240.00, NULL, NULL, 'PERCENT', 40.00, @now - INTERVAL 60 MINUTE, @now + INTERVAL 660 MINUTE, @now - INTERVAL 60 MINUTE, @now + INTERVAL 630 MINUTE, 'ACTIVE', 0, @now - INTERVAL 60 MINUTE),
(27, 'RESCUE_BOX', 1, NULL, NULL, 'Bakery Surprise Box', 'A mix of today''s breads, buns and pastries. Contents vary.', 'BAKERY', 'BAKERY', 400.00, 150.00, 5, 5, 'NONE', 0.00, @now + INTERVAL 60 MINUTE, @now + INTERVAL 360 MINUTE, @now - INTERVAL 30 MINUTE, @now + INTERVAL 330 MINUTE, 'ACTIVE', 0, @now - INTERVAL 30 MINUTE),
(28, 'RESCUE_BOX', 4, NULL, NULL, 'Dinner Rescue Box', 'Two portions of today''s surplus rice dishes and a snack.', 'MEALS', 'COOKED', 450.00, 180.00, 4, 4, 'NONE', 0.00, @now + INTERVAL 30 MINUTE, @now + INTERVAL 300 MINUTE, @now - INTERVAL 30 MINUTE, @now + INTERVAL 240 MINUTE, 'ACTIVE', 0, @now - INTERVAL 30 MINUTE);
INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value, decided_by, decided_at) VALUES
(2, 'CUSTOM', NULL, 'PERCENT', 20.00, 2, @now - INTERVAL 60 MINUTE),
(3, 'CUSTOM', NULL, 'PERCENT', 30.00, 2, @now - INTERVAL 60 MINUTE),
(4, 'CUSTOM', NULL, 'PERCENT', 40.00, 2, @now - INTERVAL 60 MINUTE),
(6, 'CUSTOM', NULL, 'FIXED', 10.00, 2, @now - INTERVAL 60 MINUTE),
(7, 'CUSTOM', NULL, 'PERCENT', 30.00, 3, @now - INTERVAL 60 MINUTE),
(8, 'CUSTOM', NULL, 'PERCENT', 20.00, 3, @now - INTERVAL 60 MINUTE),
(9, 'CUSTOM', NULL, 'PERCENT', 10.00, 3, @now - INTERVAL 60 MINUTE),
(11, 'CUSTOM', NULL, 'PERCENT', 40.00, 3, @now - INTERVAL 60 MINUTE),
(13, 'CUSTOM', NULL, 'PERCENT', 50.00, 4, @now - INTERVAL 60 MINUTE),
(14, 'CUSTOM', NULL, 'PERCENT', 10.00, 4, @now - INTERVAL 60 MINUTE),
(16, 'CUSTOM', NULL, 'PERCENT', 40.00, 4, @now - INTERVAL 60 MINUTE),
(17, 'CUSTOM', NULL, 'PERCENT', 30.00, 4, @now - INTERVAL 60 MINUTE),
(18, 'CUSTOM', NULL, 'PERCENT', 40.00, 5, @now - INTERVAL 60 MINUTE),
(20, 'CUSTOM', NULL, 'PERCENT', 30.00, 5, @now - INTERVAL 60 MINUTE),
(21, 'CUSTOM', NULL, 'PERCENT', 50.00, 5, @now - INTERVAL 60 MINUTE),
(23, 'CUSTOM', NULL, 'PERCENT', 20.00, 6, @now - INTERVAL 60 MINUTE),
(24, 'CUSTOM', NULL, 'PERCENT', 30.00, 6, @now - INTERVAL 60 MINUTE),
(26, 'CUSTOM', NULL, 'PERCENT', 40.00, 6, @now - INTERVAL 60 MINUTE);

INSERT INTO orders (id, customer_id, shop_id, status, payment_method, payment_status, payment_ref, total, original_total,
    pickup_code, pickup_start, pickup_end, hold_expires_at, created_at, confirmed_at, completed_at) VALUES
(1, 8, 1, 'COMPLETED', 'CASH_ON_PICKUP', 'PAID', NULL, 112.00, 160.00, '731904', @now - INTERVAL 1530 MINUTE, @now - INTERVAL 1320 MINUTE, @now - INTERVAL 1545 MINUTE, @now - INTERVAL 1560 MINUTE, @now - INTERVAL 1558 MINUTE, @now - INTERVAL 1470 MINUTE),
(2, 8, 4, 'COMPLETED', 'SIMULATED_ONLINE', 'PAID', 'SIM-SEED02', 132.00, 220.00, '560218', @now - INTERVAL 1470 MINUTE, @now - INTERVAL 1260 MINUTE, @now - INTERVAL 1485 MINUTE, @now - INTERVAL 1500 MINUTE, @now - INTERVAL 1498 MINUTE, @now - INTERVAL 1410 MINUTE),
(3, 9, 5, 'COMPLETED', 'CASH_ON_PICKUP', 'PAID', NULL, 350.00, 500.00, '118342', @now - INTERVAL 2970 MINUTE, @now - INTERVAL 2760 MINUTE, @now - INTERVAL 2985 MINUTE, @now - INTERVAL 3000 MINUTE, @now - INTERVAL 2998 MINUTE, @now - INTERVAL 2910 MINUTE),
(4, 10, 3, 'COMPLETED', 'SIMULATED_ONLINE', 'PAID', 'SIM-SEED04', 100.00, 180.00, '905561', @now - INTERVAL 1650 MINUTE, @now - INTERVAL 1440 MINUTE, @now - INTERVAL 1665 MINUTE, @now - INTERVAL 1680 MINUTE, @now - INTERVAL 1678 MINUTE, @now - INTERVAL 1590 MINUTE),
(5, 8, 1, 'CONFIRMED', 'CASH_ON_PICKUP', 'DUE_AT_PICKUP', NULL, 96.00, 120.00, '482913', @now - INTERVAL 60 MINUTE, @now + INTERVAL 1800 MINUTE, @now - INTERVAL 5 MINUTE, @now - INTERVAL 20 MINUTE, @now - INTERVAL 18 MINUTE, NULL);
INSERT INTO order_items (order_id, listing_id, batch_id, title, quantity, unit_price, original_unit_price) VALUES
(1, 3, 3, 'Butter Bun (4 pcs)', 2, 56.00, 80.00),
(2, 18, 19, 'Chicken Biryani', 1, 132.00, 220.00),
(3, 24, 25, 'Kalojam 1 kg', 1, 350.00, 500.00),
(4, 13, 14, 'Chicken Sandwich', 1, 100.00, 180.00),
(5, 2, 2, 'Chicken Patty', 2, 48.00, 60.00);

-- Two open reports on Beef Tehari: one more report auto-pauses the listing (threshold 3).
INSERT INTO reports (listing_id, customer_id, reason, details, status, created_at) VALUES
(19, 9, 'WRONG_EXPIRY', 'Expiry label looked edited.', 'OPEN', @now - INTERVAL 40 MINUTE),
(19, 10, 'UNSAFE', 'Smelled slightly sour.', 'OPEN', @now - INTERVAL 35 MINUTE);
UPDATE listings SET report_count = 2 WHERE id = 19;

INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at) VALUES
(1, 'SELLER_APPROVE', 'SELLER', 2, 'Documents and shop location checked.', @now - INTERVAL 27360 MINUTE),
(1, 'SELLER_APPROVE', 'SELLER', 3, 'Documents and shop location checked.', @now - INTERVAL 27360 MINUTE),
(1, 'SELLER_APPROVE', 'SELLER', 4, 'Documents and shop location checked.', @now - INTERVAL 27360 MINUTE),
(1, 'SELLER_APPROVE', 'SELLER', 5, 'Documents and shop location checked.', @now - INTERVAL 27360 MINUTE),
(1, 'SELLER_APPROVE', 'SELLER', 6, 'Documents and shop location checked.', @now - INTERVAL 27360 MINUTE);

INSERT INTO saved_locations (customer_id, label, zone_id) VALUES (8, 'HOME', 4), (8, 'UNIVERSITY', 1), (9, 'OFFICE', 7);
INSERT INTO notifications (user_id, message_key, args, link, is_read, created_at) VALUES
(1, 'notify.newSeller', 'Bhai Bhai Store', '/admin/seller?id=7', FALSE, @now - INTERVAL 2880 MINUTE),
(8, 'notify.orderConfirmed', CONCAT('Golden Crust Bakery', CHAR(31), '482913'), '/customer/order?id=5', FALSE, @now - INTERVAL 18 MINUTE);


-- Demo accounts that verified their contact are verified by e-mail too (V6).
UPDATE users SET email_verified = TRUE WHERE mobile_verified = TRUE;
