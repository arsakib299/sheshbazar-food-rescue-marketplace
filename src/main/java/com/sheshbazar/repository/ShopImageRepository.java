package com.sheshbazar.repository;

import com.sheshbazar.model.ShopImage;
import com.sheshbazar.model.ShopImageKind;

import java.util.Optional;

public interface ShopImageRepository {

    Optional<ShopImage> find(long shopId, ShopImageKind kind);

    /** Inserts or replaces the shop's picture of this kind. */
    void save(ShopImage image);

    void delete(long shopId, ShopImageKind kind);
}
