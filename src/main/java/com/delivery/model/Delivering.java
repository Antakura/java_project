package com.delivery.model;

public final class Delivering extends OrderState {

    public Delivering() {
        super("DELIVERING", "В доставке");
    }

    @Override
    public void completeDelivery(Order order) {
        transition(order, new Completed());
    }
}
