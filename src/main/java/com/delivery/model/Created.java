package com.delivery.model;

public final class Created extends OrderState {

    public Created() {
        super("CREATED", "Создан");
    }

    @Override
    public boolean allowsItemEditing() {
        return true;
    }

    @Override
    public void startCooking(Order order) {
        transition(order, new Cooking());
    }

    @Override
    public void cancel(Order order) {
        transition(order, new Cancelled());
    }
}
