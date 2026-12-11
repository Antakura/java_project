package com.delivery.model;

import com.delivery.observer.OrderObserver;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order extends AbstractEntity {
    private final long clientId;
    private final long restaurantId;
    private Long courierId;
    private OrderState state;
    private final double totalPrice;
    private final String deliveryAddress;
    private final Instant createdAt;
    private final List<OrderItem> items;
    private final List<OrderObserver> observers = new ArrayList<>();

    private Order(long id, long clientId, long restaurantId, Long courierId,
                  OrderStatus status, double totalPrice, String deliveryAddress,
                  Instant createdAt, List<OrderItem> items) {
        this.id = id;
        this.clientId = clientId;
        this.restaurantId = restaurantId;
        this.courierId = courierId;
        this.state = OrderState.of(status);
        this.totalPrice = totalPrice;
        this.deliveryAddress = deliveryAddress;
        this.createdAt = createdAt;
        this.items = new ArrayList<>(items);
    }

    public static Order create(long clientId, long restaurantId, double totalPrice,
                               String deliveryAddress, List<OrderItem> items) {
        if (clientId <= 0 || restaurantId <= 0) {
            throw new IllegalArgumentException("Order must reference a client and a restaurant");
        }
        if (totalPrice < 0) {
            throw new IllegalArgumentException("Total price cannot be negative: " + totalPrice);
        }
        if (deliveryAddress == null || deliveryAddress.isBlank()) {
            throw new IllegalArgumentException("Delivery address must not be blank");
        }
        if (items.isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one item");
        }
        return new Order(0, clientId, restaurantId, null, OrderStatus.CREATED,
                totalPrice, deliveryAddress.trim(), Instant.now(), items);
    }

    public static Order rehydrate(long id, long clientId, long restaurantId, Long courierId,
                                  OrderStatus status, double totalPrice, String deliveryAddress,
                                  Instant createdAt, List<OrderItem> items) {
        return new Order(id, clientId, restaurantId, courierId, status,
                totalPrice, deliveryAddress, createdAt, items);
    }

    public void addItem(OrderItem item) {
        if (getStatus() != OrderStatus.CREATED) {
            throw new IllegalStateException(
                    "Cannot add items to an order that is already " + getStatus());
        }
        items.add(item);
    }

    public void startCooking() {
        state.startCooking(this);
    }

    public void markReadyForDelivery() {
        state.markReadyForDelivery(this);
    }

    public void startDelivery(long courierId) {
        state.startDelivery(this, courierId);
    }

    public void completeDelivery() {
        state.completeDelivery(this);
    }

    public void cancel() {
        state.cancel(this);
    }

    void setState(OrderState next) {
        this.state = next;
        notifyObservers();
    }

    void assignCourier(long courierId) {
        if (courierId <= 0) {
            throw new IllegalArgumentException("Invalid courier id: " + courierId);
        }
        if (getStatus() == OrderStatus.COMPLETED || getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot assign a courier to a finished order");
        }
        if (this.courierId != null && this.courierId != courierId) {
            throw new IllegalStateException(
                    "Order is already assigned to courier " + this.courierId);
        }
        this.courierId = courierId;
    }

    public void addObserver(OrderObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    private void notifyObservers() {
        for (OrderObserver observer : observers) {
            observer.onStatusChanged(this);
        }
    }

    public long getClientId() {
        return clientId;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public Long getCourierId() {
        return courierId;
    }

    public OrderStatus getStatus() {
        return state.getStatus();
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    @Override
    public String toString() {
        return "Order[id=" + id + ", client=" + clientId + ", restaurant=" + restaurantId
                + ", status=" + getStatus() + ", total=" + totalPrice + "]";
    }
}
