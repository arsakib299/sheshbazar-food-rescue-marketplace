-- V19: donate unsold food. The admin keeps a list of partner organisations (NGOs, orphanages); a seller offers
-- unsold stock to one of them; if it does not accept in time, the others are asked automatically. A partner answers from a signed link in the e-mail and collects with a 6-digit code.
-- Additive and safe to run more than once: three new tables and two demo partners; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS ngos (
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

CREATE TABLE IF NOT EXISTS donations (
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
CREATE TABLE IF NOT EXISTS donation_offers (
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

-- Demo partners: their addresses can never receive mail, and only demo shops can offer items to them.
INSERT IGNORE INTO ngos (name, kind, about, address, contact, email, mobile, zone_id, lang, active, demo, created_at)
SELECT 'Demo Food Bank', 'KITCHEN', 'Example partner: serves free evening meals to families in need.', 'Demo address, TSC area, Dhaka University', 'Demo Coordinator', 'foodbank@sheshbazar.test', '01700000099', MIN(id), 'en', TRUE, TRUE, UTC_TIMESTAMP(3)
FROM zones HAVING MIN(id) IS NOT NULL;
INSERT IGNORE INTO ngos (name, kind, about, address, contact, email, mobile, zone_id, lang, active, demo, created_at)
SELECT 'Demo Children Home', 'ORPHANAGE', 'Example partner: home for 40 children aged 5 to 16.',
       'Demo address, Dhaka', 'Demo Manager', 'childrenhome@sheshbazar.test', '01700000098', MAX(id), 'bn',
       TRUE, TRUE, UTC_TIMESTAMP(3)
FROM zones HAVING MAX(id) IS NOT NULL;
