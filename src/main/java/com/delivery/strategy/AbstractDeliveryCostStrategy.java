package com.delivery.strategy;

public abstract class AbstractDeliveryCostStrategy implements DeliveryCostStrategy {

    @Override
    public final double calculateCost(double goodsTotal) {
        if (goodsTotal < 0) {
            throw new IllegalArgumentException("Goods total cannot be negative: " + goodsTotal);
        }
        return round2(rawCost(goodsTotal));
    }

    protected abstract double rawCost(double goodsTotal);

    private static double round2(double value) {
        if (value < 0) {
            throw new IllegalStateException("Delivery fee cannot be negative: " + value);
        }
        return Math.round(value * 100.0) / 100.0;
    }
}
