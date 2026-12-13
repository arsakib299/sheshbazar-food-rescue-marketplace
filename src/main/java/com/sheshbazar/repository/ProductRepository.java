package com.sheshbazar.repository;

import com.sheshbazar.model.Product;

import java.util.List;

public interface ProductRepository extends Repository<Product> {

    long insert(Product product);

    List<Product> findByShop(long shopId);

    java.util.Optional<Product> findByBarcode(long shopId, String barcode);

    /** The newest product of any shop with this barcode: a starting point for another shop's form. */
    java.util.Optional<Product> findAnyByBarcode(String barcode);

    void updateBarcode(long productId, String barcodeOrNull);

    void setActive(long productId, boolean active);

    void updateDietaryTags(long productId, String dietaryTags);

    /** Name, description, category, food type, unit and prices (an approved change request). */
    void updateDetails(Product product);
}
