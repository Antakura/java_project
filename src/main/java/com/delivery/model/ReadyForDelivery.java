package com.delivery.model;

public final class ReadyForDelivery extends OrderState {

    public ReadyForDelivery() {
        super("READY_FOR_DELIVERY", "Готов к выдаче");
    }

    @Override
    public void startDelivery(Order order, long courierId) {
        order.assignCourier(courierId);
        transition(order, new Delivering());
    }

    @Override
    public void cancel(Order order) {
        transition(order, new Cancelled());
    }
}
