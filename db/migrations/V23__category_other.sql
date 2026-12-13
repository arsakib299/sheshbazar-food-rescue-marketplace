-- One category "Others" for anything that is not food, instead of personal care and household.
-- Run once, before the new version starts. Only rows in the two old categories change.
USE sheshbazar;

ALTER TABLE products MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD','OTHER') NOT NULL;
UPDATE products SET category = 'OTHER' WHERE category IN ('PERSONAL_CARE', 'HOUSEHOLD');
ALTER TABLE products MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','OTHER') NOT NULL;
ALTER TABLE listings MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD','OTHER') NOT NULL;
UPDATE listings SET category = 'OTHER' WHERE category IN ('PERSONAL_CARE', 'HOUSEHOLD');
ALTER TABLE listings MODIFY category ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','OTHER') NOT NULL;
