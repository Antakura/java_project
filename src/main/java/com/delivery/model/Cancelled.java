package com.delivery.model;

public final class Cancelled extends OrderState {

    public Cancelled() {
        super("CANCELLED", "Отменён");
    }

    @Override
    public boolean isFinal() {
        return true;
    }
}
