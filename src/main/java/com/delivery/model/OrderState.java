package com.delivery.model;

public abstract class OrderState {

    public static final OrderState CREATED = new Created();

    public static final OrderState COOKING = new Cooking();

    public static final OrderState READY_FOR_DELIVERY = new ReadyForDelivery();

    public static final OrderState DELIVERING = new Delivering();

    public static final OrderState COMPLETED = new Completed();

    public static final OrderState CANCELLED = new Cancelled();

    public static OrderState of(OrderStatus status) {
        return switch (status) {
            case CREATED -> CREATED;
            case COOKING -> COOKING;
            case READY_FOR_DELIVERY -> READY_FOR_DELIVERY;
            case DELIVERING -> DELIVERING;
            case COMPLETED -> COMPLETED;
            case CANCELLED -> CANCELLED;
        };
    }

    public abstract OrderStatus getStatus();

    public String labelRu() {
        return getStatus().labelRu();
    }

    public void startCooking(Order order) {
        denied("start cooking");
    }

    public void markReadyForDelivery(Order order) {
        denied("mark an order ready for delivery");
    }

    public void startDelivery(Order order, long courierId) {
        denied("start delivery");
    }

    public void completeDelivery(Order order) {
        denied("complete delivery");
    }

    public void cancel(Order order) {
        denied("cancel");
    }

    public static final class Created extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.CREATED;
        }

        @Override
        public void startCooking(Order order) {
            transition(order, COOKING);
        }

        @Override
        public void cancel(Order order) {
            transition(order, CANCELLED);
        }
    }

    public static final class Cooking extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.COOKING;
        }

        @Override
        public void markReadyForDelivery(Order order) {
            transition(order, READY_FOR_DELIVERY);
        }

        @Override
        public void cancel(Order order) {
            transition(order, CANCELLED);
        }
    }

    public static final class ReadyForDelivery extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.READY_FOR_DELIVERY;
        }

        @Override
        public void startDelivery(Order order, long courierId) {
            order.assignCourier(courierId);
            transition(order, DELIVERING);
        }

        @Override
        public void cancel(Order order) {
            transition(order, CANCELLED);
        }
    }

    public static final class Delivering extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.DELIVERING;
        }

        @Override
        public void completeDelivery(Order order) {
            transition(order, COMPLETED);
        }
    }

    public static final class Completed extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.COMPLETED;
        }
    }

    public static final class Cancelled extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.CANCELLED;
        }
    }

    private static void transition(Order order, OrderState next) {
        order.setState(next);
    }

    private void denied(String action) {
        throw new IllegalStateException(
                "Cannot %s an order in state %s".formatted(action, getStatus()));
    }
}
