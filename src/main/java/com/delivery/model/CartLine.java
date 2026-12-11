package com.delivery.model;

public class CartLine {
    private final long productId;
    private final int quantity;

    public CartLine(long productId, int quantity) {
        if (productId <= 0) {
            throw new IllegalArgumentException("Cart line must reference a product");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Cart line quantity must be at least 1: " + quantity);
        }
        this.productId = productId;
        this.quantity = quantity;
    }

    public CartLine increment() {
        return new CartLine(productId, quantity + 1);
    }

    public CartLine decrement() {
        if (quantity <= 1) {
            throw new IllegalStateException("Cannot decrease a cart line below 1 unit: " + this);
        }
        return new CartLine(productId, quantity - 1);
    }

    public long getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public String toString() {
        return "CartLine[product=" + productId + ", qty=" + quantity + "]";
    }
}
