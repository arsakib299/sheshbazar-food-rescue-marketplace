package com.sheshbazar.repository;

import java.time.Instant;
import java.util.List;

/** Shops a customer saved, and who wants new-deal e-mails. */
public interface FavouriteRepository {

    /** A customer to tell about a new deal at a shop they saved. */
    record Follower(long customerId, String email, boolean emailsOn, Instant lastNotifiedAt) {
    }

    boolean isFavourite(long customerId, long shopId);

    void add(long customerId, long shopId, Instant at);

    void remove(long customerId, long shopId);

    /** Shop ids the customer saved, newest first. */
    List<Long> shopIds(long customerId);

    /** Active customers who saved the shop, with their e-mail preference. */
    List<Follower> followers(long shopId);

    void markNotified(long customerId, long shopId, Instant at);

    boolean emailsOn(long customerId);

    void setEmailsOn(long customerId, boolean on, Instant at);
}
