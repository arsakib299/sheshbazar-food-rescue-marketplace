package com.sheshbazar.repository;

import com.sheshbazar.model.ProductImage;

import java.util.Optional;

public interface ProductImageRepository {

    Optional<ProductImage> find(long productId);

    /** Inserts or replaces the product's photo (replacing also clears any old attribution). */
    void save(ProductImage image);

    /** Inserts only when the product has no photo yet; returns false if one already exists. */
    boolean saveIfAbsent(ProductImage image);

    void delete(long productId);
}
