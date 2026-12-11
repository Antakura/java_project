package com.delivery.strategy;

public final class DeliveryCostStrategyFactory {

    public enum Mode {
        FLAT_RATE,
        THRESHOLD_FREE
    }

    private final double flatRate;
    private final double thresholdBaseRate;
    private final double freeAboveTotal;

    public DeliveryCostStrategyFactory(double flatRate,
                                       double thresholdBaseRate,
                                       double freeAboveTotal) {
        this.flatRate = flatRate;
        this.thresholdBaseRate = thresholdBaseRate;
        this.freeAboveTotal = freeAboveTotal;
    }

    public DeliveryCostStrategy create(Mode mode) {
        return switch (mode) {
            case FLAT_RATE -> new FlatRateDeliveryStrategy(flatRate);
            case THRESHOLD_FREE ->
                    new ThresholdFreeDeliveryStrategy(thresholdBaseRate, freeAboveTotal);
        };
    }
}
