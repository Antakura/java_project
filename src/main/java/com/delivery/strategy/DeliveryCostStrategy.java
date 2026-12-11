package com.delivery.strategy;

public interface DeliveryCostStrategy {

    double calculateCost(double goodsTotal);

    String describe();
}
