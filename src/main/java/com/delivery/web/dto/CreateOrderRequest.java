package com.delivery.web.dto;

/**
 * Checkout request: one restaurant's part of the cart becomes one order.
 *
 * <p>There is deliberately NO {@code userId} field here: the acting client is
 * taken from the authenticated session (X-Auth-Token), so a caller can never
 * create an order on behalf of somebody else.</p>
 */
public record CreateOrderRequest(long restaurantId, String deliveryAddress) {
}
