package com.delivery.model;

public class OrderItem {
    private final long id;
    private final long orderId;
    private final long productId;
    private final int quantity;
    private final double priceAtOrder;

    private OrderItem(long id, long orderId, long productId, int quantity, double priceAtOrder) {
        this.id = id;
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.priceAtOrder = priceAtOrder;
    }

    public static OrderItem of(long orderId, long productId, int quantity, double priceAtOrder) {
        if (productId <= 0) {
            throw new IllegalArgumentException("Order item must reference a product");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Order item quantity must be at least 1: " + quantity);
        }
        if (priceAtOrder <= 0) {
            throw new IllegalArgumentException(
                    "Price at order must be positive: " + priceAtOrder);
        }
        return new OrderItem(0, orderId, productId, quantity, priceAtOrder);
    }

    public static OrderItem rehydrate(long id, long orderId, long productId,
                                      int quantity, double priceAtOrder) {
        return new OrderItem(id, orderId, productId, quantity, priceAtOrder);
    }

    public double getLineTotal() {
        return quantity * priceAtOrder;
    }

    public long getId() {
        return id;
    }

    public long getOrderId() {
        return orderId;
    }

    public long getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPriceAtOrder() {
        return priceAtOrder;
    }

    @Override
    public String toString() {
        return "OrderItem[product=" + productId + ", qty=" + quantity
                + ", price=" + priceAtOrder + "]";
    }
}
