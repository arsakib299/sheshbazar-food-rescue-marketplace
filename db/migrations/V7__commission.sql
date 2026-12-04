-- V7: platform commission. Each completed order keeps the rate and amount of commission it was charged, so a later
-- change of rate never rewrites past earnings. Orders completed before V7 keep NULL (no commission was charged).
-- Additive and safe to run more than once: adds two nullable columns; no row is changed.
-- One column per statement: TiDB cannot place a column AFTER another one added in the same ALTER.
USE sheshbazar;

SET @sb_v7a := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE orders ADD COLUMN commission_rate DECIMAL(5,2) NULL AFTER original_total',
        'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'orders' AND column_name = 'commission_rate');
PREPARE sb_v7a_stmt FROM @sb_v7a;
EXECUTE sb_v7a_stmt;
DEALLOCATE PREPARE sb_v7a_stmt;

SET @sb_v7b := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE orders ADD COLUMN commission DECIMAL(10,2) NULL AFTER commission_rate',
        'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'orders' AND column_name = 'commission');
PREPARE sb_v7b_stmt FROM @sb_v7b;
EXECUTE sb_v7b_stmt;
DEALLOCATE PREPARE sb_v7b_stmt;
