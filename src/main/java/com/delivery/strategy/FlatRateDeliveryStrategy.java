package com.delivery.strategy;

public class FlatRateDeliveryStrategy extends AbstractDeliveryCostStrategy {
    private final double rate;

    public FlatRateDeliveryStrategy(double rate) {
        if (rate < 0) {
            throw new IllegalArgumentException("Flat rate cannot be negative: " + rate);
        }
        this.rate = rate;
    }

    @Override
    protected double rawCost(double goodsTotal) {
        return rate;
    }

    @Override
    public String describe() {
        return "Плоская ставка: " + rate + " ₽ за заказ";
    }
}
