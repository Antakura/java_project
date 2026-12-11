package com.delivery.service;

import com.delivery.model.Product;
import com.delivery.model.Restaurant;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;

import java.util.List;

public class CatalogService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final ProductRepository productRepository;

    public CatalogService(UserRepository userRepository,
                          RestaurantRepository restaurantRepository,
                          ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.productRepository = productRepository;
    }

    public List<Restaurant> getRestaurants() {
        return restaurantRepository.findAll();
    }

    public List<Product> getMenu(long restaurantId) {
        ServiceGuards.requireRestaurant(restaurantRepository, restaurantId);
        return productRepository.findAvailableByRestaurantId(restaurantId);
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product updateProductAsAdmin(long actorUserId, long productId,
                                        String name, String description,
                                        Double price, Boolean isAvailable) {
        User actor = ServiceGuards.requireUser(userRepository, actorUserId);
        if (actor.getRole() != Role.ADMIN) {
            throw new IllegalStateException(
                    "Only an admin can edit products (user role: " + actor.getRole().getDbValue() + ")");
        }

        Product product = ServiceGuards.requireProduct(productRepository, productId);

        if (name != null && !name.isBlank()) {
            product.updateName(name);
        }
        if (description != null) {
            product.updateDescription(description);
        }
        if (price != null) {
            product.updatePrice(price);
        }
        if (isAvailable != null) {
            product.setAvailable(isAvailable);
        }

        productRepository.save(product);
        return product;
    }
}
