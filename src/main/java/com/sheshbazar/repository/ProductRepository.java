package com.sheshbazar.repository;

import com.sheshbazar.model.Product;

import java.util.List;

public interface ProductRepository extends Repository<Product> {

    long insert(Product product);

    List<Product> findByShop(long shopId);

    void setActive(long productId, boolean active);

    void updateDietaryTags(long productId, String dietaryTags);

    /** Name, description, category, food type, unit and prices (an approved change request). */
    void updateDetails(Product product);
}
