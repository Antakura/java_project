package com.delivery.model;

public final class Cooking extends OrderState {

    public Cooking() {
        super("COOKING", "Готовится");
    }

    @Override
    public void markReadyForDelivery(Order order) {
        transition(order, new ReadyForDelivery());
    }

    @Override
    public void cancel(Order order) {
        transition(order, new Cancelled());
    }
}
