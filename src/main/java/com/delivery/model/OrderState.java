package com.delivery.model;

import java.util.Map;
import java.util.function.Supplier;

public abstract class OrderState {

    private static final Map<String, Supplier<OrderState>> REGISTRY = Map.of(
            "CREATED", Created::new,
            "COOKING", Cooking::new,
            "READY_FOR_DELIVERY", ReadyForDelivery::new,
            "DELIVERING", Delivering::new,
            "COMPLETED", Completed::new,
            "CANCELLED", Cancelled::new);

    private final String name;
    private final String labelRu;

    protected OrderState(String name, String labelRu) {
        this.name = name;
        this.labelRu = labelRu;
    }

    public static OrderState fromName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Order status name must not be null");
        }
        Supplier<OrderState> factory = REGISTRY.get(name);
        if (factory == null) {
            throw new IllegalArgumentException("Unknown order status: " + name);
        }
        return factory.get();
    }

    public String getName() {
        return name;
    }

    public String getLabelRu() {
        return labelRu;
    }

    public boolean allowsItemEditing() {
        return false;
    }

    public boolean isFinal() {
        return false;
    }

    public void startCooking(Order order) {
        denied("start cooking");
    }

    public void markReadyForDelivery(Order order) {
        denied("mark an order ready for delivery");
    }

    public void startDelivery(Order order, long courierId) {
        denied("start delivery");
    }

    public void completeDelivery(Order order) {
        denied("complete delivery");
    }

    public void cancel(Order order) {
        denied("cancel");
    }

    protected void transition(Order order, OrderState next) {
        order.setState(next);
    }

    private void denied(String action) {
        throw new IllegalStateException(
                "Cannot %s: order is in state %s".formatted(action, name));
    }

    @Override
    public String toString() {
        return name;
    }
}
