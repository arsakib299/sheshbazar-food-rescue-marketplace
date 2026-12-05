package com.sheshbazar.repository;

import java.time.Instant;
import java.util.List;

/** Devices that turned on push notifications. */
public interface PushRepository {

    record Subscription(long id, long userId, String endpoint, String p256dh, String auth, String lang) {
    }

    /** Adds the device, or moves it to this user (a shared phone) with fresh keys. */
    void save(long userId, String endpoint, String p256dh, String auth, String lang, Instant at);

    void delete(long userId, String endpoint);

    void deleteEndpoint(String endpoint);

    List<Subscription> forUser(long userId);

    long countForUser(long userId);
}
