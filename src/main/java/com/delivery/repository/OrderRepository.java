package com.delivery.repository;

import com.delivery.model.Order;

import java.util.List;

public interface OrderRepository extends Repository<Order> {

    List<Order> findByClientId(long clientId);
}
