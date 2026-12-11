package com.delivery.model;

public class Product extends AbstractEntity {
    private String name;
    private String description;
    private double price;
    private String imageUrl;
    private boolean available;
    private final long restaurantId;

    public Product(String name, String description, double price,
                   String imageUrl, boolean available, long restaurantId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        if (price <= 0) {
            throw new IllegalArgumentException("Product price must be positive: " + price);
        }
        if (restaurantId <= 0) {
            throw new IllegalArgumentException("Product must belong to a restaurant");
        }
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.price = price;
        this.imageUrl = imageUrl == null ? "" : imageUrl.trim();
        this.available = available;
        this.restaurantId = restaurantId;
    }

    public void updateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        this.name = name.trim();
    }

    public void updateDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public void updatePrice(double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("Product price must be positive: " + price);
        }
        this.price = price;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isAvailable() {
        return available;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    @Override
    public String toString() {
        return "Product[id=" + id + ", name=" + name + ", price=" + price + "]";
    }
}
