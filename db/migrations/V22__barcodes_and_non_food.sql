-- V22: barcodes on products, and items that are not food (soap, shampoo, cleaning products).
-- Adds one column and one index, and new values at the end of four ENUM lists. No existing row changes.
-- Run once. (Running it again only reports that the column already exists.)
USE sheshbazar;

ALTER TABLE products MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD') NOT NULL;
ALTER TABLE products MODIFY food_type ENUM('COOKED','BAKERY','PACKAGED','PRODUCE','NON_FOOD') NOT NULL;
ALTER TABLE listings MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD') NOT NULL;
ALTER TABLE listings MODIFY food_type ENUM('COOKED','BAKERY','PACKAGED','PRODUCE','NON_FOOD') NOT NULL;
ALTER TABLE products ADD COLUMN barcode VARCHAR(14) NULL;
ALTER TABLE products ADD UNIQUE KEY uk_products_barcode (shop_id, barcode);
ALTER TABLE products ADD KEY idx_products_barcode (barcode);
