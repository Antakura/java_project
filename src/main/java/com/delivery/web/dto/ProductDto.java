package com.delivery.web.dto;

public record ProductDto(long id, String name, String description, double price,
                         String imageUrl, boolean isAvailable, long restaurantId,
                         String restaurantName) {
}
