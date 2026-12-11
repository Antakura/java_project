package com.delivery.model;

public abstract class OrderAction {

    public static final OrderAction START_COOKING = new StartCooking();

    public static final OrderAction MARK_READY_FOR_DELIVERY = new MarkReadyForDelivery();

    public static final OrderAction START_DELIVERY = new StartDelivery();

    public static final OrderAction COMPLETE_DELIVERY = new CompleteDelivery();

    public static final OrderAction CANCEL_ORDER = new CancelOrder();

    private final String name;
    private final OrderStatus targetStatus;
    private final String labelRu;

    protected OrderAction(String name, OrderStatus targetStatus, String labelRu) {
        this.name = name;
        this.targetStatus = targetStatus;
        this.labelRu = labelRu;
    }

    public String getName() {
        return name;
    }

    public OrderStatus getTargetStatus() {
        return targetStatus;
    }

    public String getLabelRu() {
        return labelRu;
    }

    @Override
    public String toString() {
        return name;
    }

    private static final class StartCooking extends OrderAction {
        private StartCooking() {
            super("START_COOKING", OrderStatus.COOKING, "Готовится");
        }
    }

    private static final class MarkReadyForDelivery extends OrderAction {
        private MarkReadyForDelivery() {
            super("MARK_READY_FOR_DELIVERY", OrderStatus.READY_FOR_DELIVERY, "Готов к доставке");
        }
    }

    private static final class StartDelivery extends OrderAction {
        private StartDelivery() {
            super("START_DELIVERY", OrderStatus.DELIVERING, "Забрал заказ");
        }
    }

    private static final class CompleteDelivery extends OrderAction {
        private CompleteDelivery() {
            super("COMPLETE_DELIVERY", OrderStatus.COMPLETED, "Доставлен");
        }
    }

    private static final class CancelOrder extends OrderAction {
        private CancelOrder() {
            super("CANCEL_ORDER", OrderStatus.CANCELLED, "Отменить заказ");
        }
    }
}
