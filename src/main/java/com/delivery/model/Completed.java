package com.delivery.model;

public final class Completed extends OrderState {

    public Completed() {
        super("COMPLETED", "Доставлен");
    }

    @Override
    public boolean isFinal() {
        return true;
    }
}
