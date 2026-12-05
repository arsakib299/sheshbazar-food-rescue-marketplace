-- V13: invite a friend. Every user gets a personal invite code; a new account remembers who invited it.
-- When an invited shop completes its first pickup, both shops get a commission-free month (commission_waivers:
-- orders completed in that month are charged 0%). referral_rewards makes sure a reward is given only once.
-- Additive and safe to run more than once: two nullable columns (one per ALTER for TiDB) and a unique index,
-- each added only when missing, and two new tables; no existing row changes.
USE sheshbazar;

SET @sb_v13a := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD COLUMN referral_code VARCHAR(16) NULL AFTER email_verified',
        'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'referral_code');
PREPARE sb_v13a_stmt FROM @sb_v13a;
EXECUTE sb_v13a_stmt;
DEALLOCATE PREPARE sb_v13a_stmt;

SET @sb_v13b := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD COLUMN referred_by BIGINT NULL AFTER referral_code',
        'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'referred_by');
PREPARE sb_v13b_stmt FROM @sb_v13b;
EXECUTE sb_v13b_stmt;
DEALLOCATE PREPARE sb_v13b_stmt;

SET @sb_v13c := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD UNIQUE KEY uk_users_referral_code (referral_code)',
        'DO 0')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'users' AND index_name = 'uk_users_referral_code');
PREPARE sb_v13c_stmt FROM @sb_v13c;
EXECUTE sb_v13c_stmt;
DEALLOCATE PREPARE sb_v13c_stmt;

SET @sb_v13d := (SELECT IF(COUNT(*) = 0,
        'ALTER TABLE users ADD KEY idx_users_referred_by (referred_by)',
        'DO 0')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'users' AND index_name = 'idx_users_referred_by');
PREPARE sb_v13d_stmt FROM @sb_v13d;
EXECUTE sb_v13d_stmt;
DEALLOCATE PREPARE sb_v13d_stmt;

CREATE TABLE IF NOT EXISTS referral_rewards (
    referred_user_id  BIGINT PRIMARY KEY,
    referrer_user_id  BIGINT NOT NULL,
    rewarded_at       DATETIME(3) NOT NULL,
    KEY idx_referral_rewards_referrer (referrer_user_id),
    CONSTRAINT fk_referral_rewards_referred FOREIGN KEY (referred_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_referral_rewards_referrer FOREIGN KEY (referrer_user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS commission_waivers (
    shop_id           BIGINT NOT NULL,
    period            CHAR(7) NOT NULL,          -- yyyy-MM, Bangladesh time
    reason            VARCHAR(20) NOT NULL,      -- REFERRAL
    referred_user_id  BIGINT NULL,               -- the invited shop's seller that earned it
    created_at        DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, period),
    CONSTRAINT fk_commission_waivers_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;
