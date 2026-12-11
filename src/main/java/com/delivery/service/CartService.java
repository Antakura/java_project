package com.delivery.service;

import com.delivery.model.CartLine;
import com.delivery.model.Product;
import com.delivery.repository.ProductRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CartService {

    private final Map<Long, Map<Long, CartLine>> carts = new ConcurrentHashMap<>();

    private final ProductRepository productRepository;

    public CartService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void addToCart(long userId, long productId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid user id: " + userId);
        }
        Product product = ServiceGuards.requireProduct(productRepository, productId);
        if (!product.isAvailable()) {
            throw new IllegalStateException("Product is not available: " + product.getName());
        }
        carts.computeIfAbsent(userId, key -> new ConcurrentHashMap<>())
                .compute(productId, (id, line) -> line == null ? new CartLine(id, 1) : line.increment());
    }

    public void decrementItem(long userId, long productId) {
        Map<Long, CartLine> cart = carts.get(userId);
        if (cart == null) {
            return;
        }
        cart.computeIfPresent(productId, (id, line) ->
                line.getQuantity() > 1 ? line.decrement() : null);
    }

    public void removeItem(long userId, long productId) {
        Map<Long, CartLine> cart = carts.get(userId);
        if (cart != null) {
            cart.remove(productId);
        }
    }

    public void clearCart(long userId) {
        carts.remove(userId);
    }

    public Map<Long, List<CartLine>> getSplitByRestaurant(long userId) {
        Map<Long, List<CartLine>> split = new LinkedHashMap<>();
        Map<Long, CartLine> cart = carts.get(userId);
        if (cart == null) {
            return split;
        }
        for (CartLine line : cart.values()) {
            Product product = productRepository.findById(line.getProductId()).orElse(null);
            if (product == null) {
                continue;
            }
            split.computeIfAbsent(product.getRestaurantId(), key -> new ArrayList<>())
                    .add(line);
        }
        return split;
    }

    public List<CartLine> getLinesForRestaurant(long userId, long restaurantId) {
        return getSplitByRestaurant(userId).getOrDefault(restaurantId, List.of());
    }

    public void clearRestaurant(long userId, long restaurantId) {
        Map<Long, CartLine> cart = carts.get(userId);
        if (cart == null) {
            return;
        }
        cart.entrySet().removeIf(entry -> {
            Product product = productRepository.findById(entry.getKey()).orElse(null);
            return product == null || product.getRestaurantId() == restaurantId;
        });
    }
}
