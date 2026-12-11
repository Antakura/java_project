package com.delivery.observer;

import com.delivery.model.Order;

public interface OrderObserver {
    void onStatusChanged(Order order);
}
