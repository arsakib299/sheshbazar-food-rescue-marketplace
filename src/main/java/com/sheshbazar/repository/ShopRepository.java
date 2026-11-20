package com.sheshbazar.repository;

import com.sheshbazar.model.Shop;

import java.util.List;
import java.util.Optional;

public interface ShopRepository extends Repository<Shop> {

    Optional<Shop> findBySellerId(long sellerId);

    long insert(Shop shop);

    void update(Shop shop);

    /** Verified shops ranked by completed pickups, then by live listings. */
    List<Shop> findPopular(int limit);
}
