-- V14: phone and browser notifications (Web Push). One row per device that turned notifications on; the endpoint
-- is the push service address of that device, p256dh/auth its encryption keys. A device that unsubscribes or
-- whose push service answers "gone" is removed.
-- Additive and safe to run more than once: creates one table; no existing row changes.
USE sheshbazar;

CREATE TABLE IF NOT EXISTS push_subscriptions (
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
