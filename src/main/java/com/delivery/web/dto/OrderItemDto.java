package com.delivery.web.dto;

public record OrderItemDto(long productId, String name, int quantity, double priceAtOrder) {
}
