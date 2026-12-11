package com.delivery.web.dto;

public record CreateOrderRequest(long restaurantId, String deliveryAddress) {
}
