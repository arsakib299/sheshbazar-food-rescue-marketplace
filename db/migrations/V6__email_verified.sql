-- V6: e-mail verification (a 6-digit code sent by e-mail replaces the mobile code; SMS costs money).
-- Additive and safe to run more than once: adds one column; no row is deleted.
USE sheshbazar;

-- MySQL 8 has no "ADD COLUMN IF NOT EXISTS", so the column is added only when information_schema lacks it.
SET @sb_v6 := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE AFTER mobile_verified',
        'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'email_verified');
PREPARE sb_v6_stmt FROM @sb_v6;
EXECUTE sb_v6_stmt;
DEALLOCATE PREPARE sb_v6_stmt;

-- Accounts that already proved a contact channel (the mobile code) keep their verified status.
UPDATE users SET email_verified = TRUE WHERE mobile_verified = TRUE AND email_verified = FALSE;
