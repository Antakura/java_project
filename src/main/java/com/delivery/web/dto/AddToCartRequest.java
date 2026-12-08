package com.delivery.web.dto;

/** Product id for a cart quantity operation (POST /api/cart/add or /api/cart/decrease). */
public record AddToCartRequest(long productId) {
}
