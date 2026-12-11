package com.delivery.service;

import com.delivery.model.Client;
import com.delivery.model.Courier;
import com.delivery.model.Product;
import com.delivery.model.Restaurant;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.CourierRepository;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;

public final class ServiceGuards {

    private ServiceGuards() {
    }

    public static User requireUser(UserRepository users, long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
    }

    public static void requireRole(User user, Role expected, String action) {
        if (user.getRole() != expected) {
            throw new IllegalStateException(
                    "User " + user.getUsername() + " (" + user.getRole().getDbValue()
                            + ") cannot " + action);
        }
    }

    public static Courier requireCourierProfile(CourierRepository couriers, long userId) {
        return couriers.findByIdUser(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "Courier profile not found for user " + userId));
    }

    public static Client requireClientProfile(ClientRepository clients, long userId) {
        return clients.findByIdUser(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "Client profile not found for user " + userId));
    }

    public static Restaurant requireRestaurant(RestaurantRepository restaurants, long restaurantId) {
        return restaurants.findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException("Restaurant not found: " + restaurantId));
    }

    public static Product requireProduct(ProductRepository products, long productId) {
        return products.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
    }
}
