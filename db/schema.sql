-- SheshBazar schema (MySQL 8). All DATETIME columns hold UTC.
CREATE DATABASE IF NOT EXISTS sheshbazar CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sheshbazar;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS product_images, shop_images, saved_locations, settings, audit_log, reports, alert_log, notifications,
    order_items, orders, discount_rules, listings, batches, products, shops, zones,
    sellers, customers, users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    role             ENUM('CUSTOMER','SELLER','ADMIN') NOT NULL,
    full_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(150) NOT NULL,
    mobile           VARCHAR(20)  NOT NULL,
    password_hash    VARCHAR(200) NOT NULL,
    mobile_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified   BOOLEAN NOT NULL DEFAULT FALSE,
    referral_code    VARCHAR(16) NULL,
    referred_by      BIGINT NULL,
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    failed_logins    INT NOT NULL DEFAULT 0,
    locked_until     DATETIME(3) NULL,
    created_at       DATETIME(3) NOT NULL,
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_mobile (mobile),
    UNIQUE KEY uk_users_referral_code (referral_code),
    KEY idx_users_referred_by (referred_by),
    KEY idx_users_role (role)
) ENGINE=InnoDB;

CREATE TABLE customers (
    user_id        BIGINT PRIMARY KEY,
    no_show_count  INT NOT NULL DEFAULT 0,
    cod_allowed    BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_customers_noshow CHECK (no_show_count >= 0)
) ENGINE=InnoDB;

CREATE TABLE sellers (
    user_id            BIGINT PRIMARY KEY,
    status             ENUM('PENDING','VERIFIED','REJECTED','SUSPENDED') NOT NULL DEFAULT 'PENDING',
    admin_note         VARCHAR(500) NULL,
    status_changed_at  DATETIME(3) NOT NULL,
    alert_thresholds   VARCHAR(40) NOT NULL DEFAULT '72,24,12,6',
    CONSTRAINT fk_sellers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    KEY idx_sellers_status (status)
) ENGINE=InnoDB;

CREATE TABLE zones (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    name_bn   VARCHAR(100) NOT NULL,
    type      ENUM('CAMPUS','MARKET','NEIGHBOURHOOD') NOT NULL,
    district  VARCHAR(60) NOT NULL,
    locality  VARCHAR(150) NULL,
    lat       DECIMAL(9,6) NOT NULL,
    lon       DECIMAL(9,6) NOT NULL,
    popular   BOOLEAN NOT NULL DEFAULT FALSE,
    KEY idx_zones_coords (lat, lon)
) ENGINE=InnoDB;

CREATE TABLE shops (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    seller_id   BIGINT NOT NULL,
    name        VARCHAR(120) NOT NULL,
    category    ENUM('BAKERY','GROCERY','SUPERMARKET','RESTAURANT','SWEET_SHOP','LOCAL_SHOP') NOT NULL,
    address     VARCHAR(255) NOT NULL,
    division    VARCHAR(60) NOT NULL,
    district    VARCHAR(60) NOT NULL,
    area        VARCHAR(80) NOT NULL,
    zone_id     BIGINT NOT NULL,
    lat         DECIMAL(9,6) NOT NULL,
    lon         DECIMAL(9,6) NOT NULL,
    opens_at    TIME NULL,
    closes_at   TIME NULL,
    weekly_report_email BOOLEAN NOT NULL DEFAULT TRUE,  -- V16: seller gets the Monday report e-mail
    poster_opened_at DATETIME(3) NULL,                  -- V18: seller first opened the QR poster (checklist step)
    created_at  DATETIME(3) NOT NULL,
    UNIQUE KEY uk_shops_seller (seller_id),
    KEY idx_shops_coords (lat, lon),
    CONSTRAINT fk_shops_seller FOREIGN KEY (seller_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_shops_zone FOREIGN KEY (zone_id) REFERENCES zones(id)
) ENGINE=InnoDB;

CREATE TABLE shop_images (
    shop_id       BIGINT NOT NULL,
    kind          ENUM('LOGO','COVER') NOT NULL,
    content_type  VARCHAR(30) NOT NULL,
    data          MEDIUMBLOB NOT NULL,
    byte_size     INT NOT NULL,
    updated_at    DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, kind),
    CONSTRAINT fk_shop_images_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT chk_shop_images_size CHECK (byte_size > 0 AND byte_size <= 2097152)
) ENGINE=InnoDB;

CREATE TABLE products (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    shop_id         BIGINT NOT NULL,
    name            VARCHAR(120) NOT NULL,
    description     VARCHAR(500) NULL,
    dietary_tags    VARCHAR(300) NULL,
    category        ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD') NOT NULL,
    food_type       ENUM('COOKED','BAKERY','PACKAGED','PRODUCE','NON_FOOD') NOT NULL,
    unit            VARCHAR(40) NOT NULL,
    original_price  DECIMAL(10,2) NOT NULL,
    floor_price     DECIMAL(10,2) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      DATETIME(3) NOT NULL,
    KEY idx_products_shop (shop_id, active),
    barcode         VARCHAR(14) NULL,                  -- V22: EAN/UPC digits
    UNIQUE KEY uk_products_barcode (shop_id, barcode),
    KEY idx_products_barcode (barcode),
    CONSTRAINT fk_products_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT chk_products_price CHECK (original_price > 0 AND floor_price >= 0 AND floor_price <= original_price)
) ENGINE=InnoDB;

CREATE TABLE product_images (
    product_id    BIGINT NOT NULL,
    content_type  VARCHAR(30) NOT NULL,
    data          MEDIUMBLOB NOT NULL,
    byte_size     INT NOT NULL,
    source_url    VARCHAR(500) NULL,   -- attribution, only for imported freely licensed photos
    credit        VARCHAR(300) NULL,
    license       VARCHAR(80) NULL,
    license_url   VARCHAR(300) NULL,
    updated_at    DATETIME(3) NOT NULL,
    PRIMARY KEY (product_id),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT chk_product_images_size CHECK (byte_size > 0 AND byte_size <= 2097152)
) ENGINE=InnoDB;

CREATE TABLE batches (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id        BIGINT NOT NULL,
    batch_number      VARCHAR(40) NOT NULL,
    quantity          INT NOT NULL,
    initial_quantity  INT NOT NULL,
    expiry_at         DATETIME(3) NOT NULL,
    status            ENUM('ACTIVE','PAUSED','EXPIRED','REMOVED') NOT NULL DEFAULT 'ACTIVE',
    created_at        DATETIME(3) NOT NULL,
    UNIQUE KEY uk_batches_number (product_id, batch_number),
    KEY idx_batches_expiry (expiry_at),
    KEY idx_batches_status (status, expiry_at),
    CONSTRAINT fk_batches_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT chk_batches_qty CHECK (quantity >= 0 AND initial_quantity > 0 AND quantity <= initial_quantity)
) ENGINE=InnoDB;

CREATE TABLE listings (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    type            ENUM('SINGLE','RESCUE_BOX') NOT NULL,
    shop_id         BIGINT NOT NULL,
    product_id      BIGINT NULL,
    batch_id        BIGINT NULL,
    title           VARCHAR(120) NOT NULL,
    description     VARCHAR(500) NULL,
    dietary_tags    VARCHAR(300) NULL,
    category        ENUM('BAKERY','MEALS','SWEETS','GROCERY','DAIRY','PRODUCE','SNACKS','BEVERAGES','PERSONAL_CARE','HOUSEHOLD') NOT NULL,
    food_type       ENUM('COOKED','BAKERY','PACKAGED','PRODUCE','NON_FOOD') NOT NULL,
    -- For RESCUE_BOX: original_price = declared minimum value, floor_price = fixed box price.
    original_price  DECIMAL(10,2) NOT NULL,
    floor_price     DECIMAL(10,2) NOT NULL,
    box_total       INT NULL,
    box_remaining   INT NULL,
    discount_type   ENUM('NONE','PERCENT','FIXED') NOT NULL DEFAULT 'NONE',
    discount_value  DECIMAL(10,2) NOT NULL DEFAULT 0,
    pickup_start    DATETIME(3) NOT NULL,
    pickup_end      DATETIME(3) NOT NULL,
    listed_at       DATETIME(3) NOT NULL,
    sell_until      DATETIME(3) NOT NULL,
    status          ENUM('ACTIVE','PAUSED','EXPIRED','REMOVED') NOT NULL DEFAULT 'ACTIVE',
    report_count    INT NOT NULL DEFAULT 0,
    created_at      DATETIME(3) NOT NULL,
    UNIQUE KEY uk_listings_batch (batch_id),
    KEY idx_listings_shop_status (shop_id, status),
    KEY idx_listings_status_until (status, sell_until),
    CONSTRAINT fk_listings_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_listings_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_listings_batch FOREIGN KEY (batch_id) REFERENCES batches(id),
    CONSTRAINT chk_listings_price CHECK (original_price > 0 AND floor_price >= 0 AND floor_price <= original_price),
    CONSTRAINT chk_listings_box CHECK (box_remaining IS NULL OR (box_remaining >= 0 AND box_remaining <= box_total)),
    CONSTRAINT chk_listings_window CHECK (pickup_end > pickup_start),
    CONSTRAINT chk_listings_discount CHECK (discount_value >= 0)
) ENGINE=InnoDB;

CREATE TABLE discount_rules (
    id                 BIGINT PRIMARY KEY AUTO_INCREMENT,
    listing_id         BIGINT NOT NULL,
    decision           ENUM('ACCEPTED','MODIFIED','REJECTED','CUSTOM','REMOVED') NOT NULL,
    suggested_percent  INT NULL,
    discount_type      ENUM('NONE','PERCENT','FIXED') NOT NULL,
    discount_value     DECIMAL(10,2) NOT NULL,
    decided_by         BIGINT NOT NULL,
    decided_at         DATETIME(3) NOT NULL,
    KEY idx_discount_rules_listing (listing_id),
    CONSTRAINT fk_discount_rules_listing FOREIGN KEY (listing_id) REFERENCES listings(id) ON DELETE CASCADE,
    CONSTRAINT fk_discount_rules_user FOREIGN KEY (decided_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE orders (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id      BIGINT NOT NULL,
    shop_id          BIGINT NOT NULL,
    status           ENUM('HELD','CONFIRMED','COMPLETED','CANCELLED','EXPIRED','NO_SHOW') NOT NULL,
    payment_method   ENUM('CASH_ON_PICKUP','SIMULATED_ONLINE') NULL,
    payment_status   ENUM('UNPAID','DUE_AT_PICKUP','PAID','REFUNDED') NOT NULL DEFAULT 'UNPAID',
    payment_ref      VARCHAR(40) NULL,
    total            DECIMAL(10,2) NOT NULL,
    original_total   DECIMAL(10,2) NOT NULL,
    commission_rate  DECIMAL(5,2)  NULL,      -- percent charged when completed (V7); NULL = before commission
    commission       DECIMAL(10,2) NULL,
    pickup_code      CHAR(6) NOT NULL,
    pickup_start     DATETIME(3) NOT NULL,
    pickup_end       DATETIME(3) NOT NULL,
    hold_expires_at  DATETIME(3) NOT NULL,
    created_at       DATETIME(3) NOT NULL,
    confirmed_at     DATETIME(3) NULL,
    completed_at     DATETIME(3) NULL,
    pickup_reminded_at DATETIME(3) NULL,  -- V15: the "pickup ends soon" reminder was sent
    review_prompted_at DATETIME(3) NULL,  -- V18: the "how was your food?" prompt was sent
    KEY idx_orders_customer (customer_id, created_at),
    KEY idx_orders_shop_status (shop_id, status),
    KEY idx_orders_hold (status, hold_expires_at),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES users(id),
    CONSTRAINT fk_orders_shop FOREIGN KEY (shop_id) REFERENCES shops(id),
    CONSTRAINT chk_orders_total CHECK (total >= 0 AND original_total >= total)
) ENGINE=InnoDB;

CREATE TABLE order_items (
    id                   BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id             BIGINT NOT NULL,
    listing_id           BIGINT NOT NULL,
    batch_id             BIGINT NULL,
    title                VARCHAR(120) NOT NULL,
    quantity             INT NOT NULL,
    unit_price           DECIMAL(10,2) NOT NULL,  -- price paid at purchase time, never recomputed
    original_unit_price  DECIMAL(10,2) NOT NULL,
    KEY idx_order_items_order (order_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_listing FOREIGN KEY (listing_id) REFERENCES listings(id),
    CONSTRAINT chk_order_items CHECK (quantity > 0 AND unit_price >= 0 AND original_unit_price >= unit_price)
) ENGINE=InnoDB;

CREATE TABLE notifications (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id      BIGINT NOT NULL,
    message_key  VARCHAR(80) NOT NULL,
    args         VARCHAR(500) NULL,
    link         VARCHAR(200) NULL,
    is_read      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   DATETIME(3) NOT NULL,
    KEY idx_notifications_user (user_id, is_read, created_at),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE alert_log (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_id         BIGINT NOT NULL,
    threshold_hours  INT NOT NULL,
    created_at       DATETIME(3) NOT NULL,
    UNIQUE KEY uk_alert_once (batch_id, threshold_hours),
    CONSTRAINT fk_alert_log_batch FOREIGN KEY (batch_id) REFERENCES batches(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE reports (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    listing_id   BIGINT NOT NULL,
    customer_id  BIGINT NOT NULL,
    reason       ENUM('WRONG_EXPIRY','UNSAFE','WRONG_INFO','OTHER') NOT NULL,
    details      VARCHAR(500) NULL,
    status       ENUM('OPEN','RESOLVED','DISMISSED') NOT NULL DEFAULT 'OPEN',
    created_at   DATETIME(3) NOT NULL,
    UNIQUE KEY uk_reports_once (listing_id, customer_id),
    CONSTRAINT fk_reports_listing FOREIGN KEY (listing_id) REFERENCES listings(id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE audit_log (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_id     BIGINT NOT NULL,
    action       VARCHAR(40) NOT NULL,
    target_type  VARCHAR(30) NOT NULL,
    target_id    BIGINT NOT NULL,
    reason       VARCHAR(500) NULL,
    created_at   DATETIME(3) NOT NULL,
    KEY idx_audit_target (target_type, target_id),
    KEY idx_audit_created (created_at),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE commission_payments (
    shop_id      BIGINT NOT NULL,
    period       CHAR(7) NOT NULL,            -- yyyy-MM, Bangladesh time
    amount       DECIMAL(10,2) NOT NULL,
    paid_at      DATETIME(3) NOT NULL,
    recorded_by  BIGINT NOT NULL,
    note         VARCHAR(200) NULL,
    PRIMARY KEY (shop_id, period),
    CONSTRAINT fk_commission_payments_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_commission_payments_admin FOREIGN KEY (recorded_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE favourite_shops (
    customer_id       BIGINT NOT NULL,
    shop_id           BIGINT NOT NULL,
    created_at        DATETIME(3) NOT NULL,
    last_notified_at  DATETIME(3) NULL,
    PRIMARY KEY (customer_id, shop_id),
    KEY idx_favourite_shops_shop (shop_id),
    CONSTRAINT fk_favourite_shops_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_favourite_shops_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Customers who turned off new-deal e-mails (in-app notifications still arrive).
CREATE TABLE deal_email_optouts (
    customer_id  BIGINT PRIMARY KEY,
    created_at   DATETIME(3) NOT NULL,
    CONSTRAINT fk_deal_email_optouts_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE shop_reviews (
    order_id     BIGINT PRIMARY KEY,
    shop_id      BIGINT NOT NULL,
    customer_id  BIGINT NOT NULL,
    rating       TINYINT NOT NULL,
    comment      VARCHAR(300) NULL,
    created_at   DATETIME(3) NOT NULL,
    KEY idx_shop_reviews_shop (shop_id, created_at),
    CONSTRAINT fk_shop_reviews_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_shop_reviews_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_shop_reviews_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_shop_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE box_schedules (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    shop_id          BIGINT NOT NULL,
    title            VARCHAR(120) NOT NULL,
    description      VARCHAR(500) NULL,
    dietary_tags     VARCHAR(300) NULL,
    category         VARCHAR(20) NOT NULL,
    food_type        VARCHAR(20) NOT NULL,
    box_price        DECIMAL(10,2) NOT NULL,
    min_value        DECIMAL(10,2) NOT NULL,
    box_count        INT NOT NULL,
    pickup_start     TIME NOT NULL,         -- Bangladesh time
    pickup_end       TIME NOT NULL,         -- earlier than pickup_start = ends after midnight
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    last_listed_on   DATE NULL,             -- Bangladesh date of the last box listed
    created_at       DATETIME(3) NOT NULL,
    KEY idx_box_schedules_shop (shop_id),
    CONSTRAINT fk_box_schedules_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE settings (
    k  VARCHAR(60) PRIMARY KEY,
    v  VARCHAR(200) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE saved_locations (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id  BIGINT NOT NULL,
    label        ENUM('HOME','UNIVERSITY','OFFICE') NOT NULL,
    zone_id      BIGINT NOT NULL,
    UNIQUE KEY uk_saved_location (customer_id, label),
    CONSTRAINT fk_saved_locations_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_locations_zone FOREIGN KEY (zone_id) REFERENCES zones(id)
) ENGINE=InnoDB;

INSERT INTO settings (k, v) VALUES
    ('clock.offset.seconds', '0'),
    ('stop_selling_buffer_minutes', '30'),
    ('no_show_limit', '3'),
    ('report_pause_threshold', '3'),
    ('hold_minutes', '15');

CREATE TABLE referral_rewards (
    referred_user_id  BIGINT PRIMARY KEY,
    referrer_user_id  BIGINT NOT NULL,
    rewarded_at       DATETIME(3) NOT NULL,
    KEY idx_referral_rewards_referrer (referrer_user_id),
    CONSTRAINT fk_referral_rewards_referred FOREIGN KEY (referred_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_referral_rewards_referrer FOREIGN KEY (referrer_user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE commission_waivers (
    shop_id           BIGINT NOT NULL,
    period            CHAR(7) NOT NULL,          -- yyyy-MM, Bangladesh time
    reason            VARCHAR(20) NOT NULL,      -- REFERRAL
    referred_user_id  BIGINT NULL,               -- the invited shop's seller that earned it
    created_at        DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, period),
    CONSTRAINT fk_commission_waivers_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- V16: which week's report e-mail was sent to which shop (never twice).
CREATE TABLE seller_weekly_reports (
    shop_id     BIGINT NOT NULL,
    week_start  DATE NOT NULL,            -- Monday of the reported week, Bangladesh time
    sent_at     DATETIME(3) NOT NULL,
    PRIMARY KEY (shop_id, week_start),
    CONSTRAINT fk_weekly_reports_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE change_requests (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    kind        ENUM('SHOP','PRODUCT') NOT NULL,
    shop_id     BIGINT NOT NULL,
    product_id  BIGINT NULL,
    seller_id   BIGINT NOT NULL,
    old_values  TEXT NOT NULL,             -- V17: one "field=value" line each, values URL-encoded
    new_values  TEXT NOT NULL,
    note        VARCHAR(500) NULL,         -- optional message from the seller to the admin
    status      ENUM('PENDING','APPROVED','REJECTED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    admin_note  VARCHAR(300) NULL,
    created_at  DATETIME(3) NOT NULL,
    decided_at  DATETIME(3) NULL,
    decided_by  BIGINT NULL,
    KEY idx_change_requests_status (status, created_at),
    KEY idx_change_requests_shop (shop_id, status),
    CONSTRAINT fk_change_requests_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_change_requests_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE push_subscriptions (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id       BIGINT NOT NULL,
    endpoint      VARCHAR(500) NOT NULL,
    p256dh        VARCHAR(100) NOT NULL,
    auth          VARCHAR(40) NOT NULL,
    lang          VARCHAR(5) NOT NULL DEFAULT 'en',
    created_at    DATETIME(3) NOT NULL,
    UNIQUE KEY uk_push_endpoint (endpoint),
    KEY idx_push_user (user_id),
    CONSTRAINT fk_push_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- V19: partner organisations and donated food.
CREATE TABLE ngos (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(120) NOT NULL,
    kind        ENUM('NGO','ORPHANAGE','KITCHEN','SHELTER','RELIGIOUS') NOT NULL DEFAULT 'NGO',
    about       VARCHAR(200) NOT NULL DEFAULT '',  -- who they help, shown to the seller before donating
    address     VARCHAR(255) NOT NULL DEFAULT '',
    contact     VARCHAR(100) NOT NULL,         -- person who agreed to receive the offers
    email       VARCHAR(150) NOT NULL,         -- offers go here; a *.test address is never e-mailed
    mobile      VARCHAR(20)  NOT NULL,
    zone_id     BIGINT NOT NULL,               -- nearest pickup zone, used to sort partners by distance
    lang        CHAR(2) NOT NULL DEFAULT 'bn', -- language suggested to the seller
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    demo        BOOLEAN NOT NULL DEFAULT FALSE,  -- for trying the feature: only demo shops see it
    created_at  DATETIME(3) NOT NULL,
    UNIQUE KEY uk_ngos_email (email),
    CONSTRAINT fk_ngos_zone FOREIGN KEY (zone_id) REFERENCES zones(id)
) ENGINE=InnoDB;

CREATE TABLE donations (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    shop_id       BIGINT NOT NULL,
    ngo_id        BIGINT NULL,                 -- the organisation that accepted; NULL until one does
    listing_id    BIGINT NOT NULL,
    batch_id      BIGINT NULL,                 -- NULL for a Rescue Box
    title         VARCHAR(120) NOT NULL,
    quantity      INT NOT NULL,
    unit_value    DECIMAL(10,2) NOT NULL,      -- regular price at the time, for the totals
    note          VARCHAR(300) NULL,
    lang          CHAR(2) NOT NULL DEFAULT 'bn',  -- language the seller chose for the messages
    status        ENUM('OFFERED','ACCEPTED','COLLECTED','DECLINED','CANCELLED','EXPIRED','MISSED') NOT NULL DEFAULT 'OFFERED',
    pickup_code   CHAR(6) NOT NULL,
    respond_by    DATETIME(3) NOT NULL,        -- unanswered after this: back on sale
    collect_by    DATETIME(3) NOT NULL,        -- always before the food-safety limit
    created_at    DATETIME(3) NOT NULL,
    responded_at  DATETIME(3) NULL,
    closed_at     DATETIME(3) NULL,
    KEY idx_donations_shop (shop_id, created_at),
    KEY idx_donations_status (status, respond_by),
    KEY idx_donations_ngo (ngo_id),
    CONSTRAINT fk_donations_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_donations_ngo FOREIGN KEY (ngo_id) REFERENCES ngos(id),
    CONSTRAINT fk_donations_listing FOREIGN KEY (listing_id) REFERENCES listings(id) ON DELETE CASCADE,
    CONSTRAINT chk_donations_quantity CHECK (quantity > 0)
) ENGINE=InnoDB;

-- Who is asked, and when. The seller's first choice is asked at once; the others only when it declines or does not
-- answer in time (opens_at). From then on the first to accept receives the items.
CREATE TABLE donation_offers (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    donation_id   BIGINT NOT NULL,
    ngo_id        BIGINT NOT NULL,
    answer        ENUM('WAITING','ACCEPTED','DECLINED') NOT NULL DEFAULT 'WAITING',
    answered_at   DATETIME(3) NULL,
    opens_at      DATETIME(3) NOT NULL,
    sent          BOOLEAN NOT NULL DEFAULT FALSE,   -- the offer e-mail has gone out
    KEY idx_donation_offers_due (sent, opens_at),
    UNIQUE KEY uk_donation_offers (donation_id, ngo_id),
    KEY idx_donation_offers_ngo (ngo_id),
    CONSTRAINT fk_donation_offers_donation FOREIGN KEY (donation_id) REFERENCES donations(id) ON DELETE CASCADE,
    CONSTRAINT fk_donation_offers_ngo FOREIGN KEY (ngo_id) REFERENCES ngos(id)
) ENGINE=InnoDB;

-- V21: problems reported after pickup.
CREATE TABLE order_issues (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id       BIGINT NOT NULL,
    shop_id        BIGINT NOT NULL,
    customer_id    BIGINT NOT NULL,
    kind           ENUM('QUALITY','EXPIRED','MISSING','WRONG_ITEM','OTHER') NOT NULL,
    details        VARCHAR(500) NOT NULL,
    photo          MEDIUMBLOB NULL,
    photo_type     VARCHAR(30) NULL,
    status         ENUM('OPEN','ANSWERED','ESCALATED','RESOLVED','UPHELD','DISMISSED') NOT NULL DEFAULT 'OPEN',
    offer          ENUM('REFUND','REPLACEMENT','EXPLANATION') NULL,  -- what the shop offered
    reply          VARCHAR(500) NULL,
    admin_note     VARCHAR(500) NULL,
    created_at     DATETIME(3) NOT NULL,
    replied_at     DATETIME(3) NULL,
    closed_at      DATETIME(3) NULL,
    UNIQUE KEY uk_order_issues_order (order_id),                     -- one case per order
    KEY idx_order_issues_shop (shop_id, status),
    KEY idx_order_issues_status (status, created_at),
    CONSTRAINT fk_order_issues_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_issues_shop FOREIGN KEY (shop_id) REFERENCES shops(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_issues_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
