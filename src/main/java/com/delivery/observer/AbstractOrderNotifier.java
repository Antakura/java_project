package com.delivery.observer;

import com.delivery.model.Order;

public abstract class AbstractOrderNotifier implements OrderObserver {

    private final String tag;

    protected AbstractOrderNotifier(String tag) {
        this.tag = tag;
    }

    @Override
    public final void onStatusChanged(Order order) {
        System.out.println("[" + tag + "] Order " + order.getId() + " " + verb() + ": " + order.getStatus());
    }

    protected String verb() {
        return "status changed to";
    }
}
