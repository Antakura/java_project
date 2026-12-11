package com.delivery.repository;

import com.delivery.model.Product;

import java.util.List;

public interface ProductRepository extends Repository<Product> {

    List<Product> findByRestaurantId(long restaurantId);

    List<Product> findAvailableByRestaurantId(long restaurantId);
}
