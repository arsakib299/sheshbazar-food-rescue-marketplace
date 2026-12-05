-- V11: daily Rescue Boxes. A seller can repeat a box every day at the same pickup time; the application lists
-- each day's box automatically (through the normal Rescue Box rules) a few hours before pickup starts.
-- Additive and safe to run more than once: creates one table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS box_schedules (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    shop_id          BIGINT NOT NULL,
    title            VARCHAR(120) NOT NULL,
    description      VARCHAR(500) NULL,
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
