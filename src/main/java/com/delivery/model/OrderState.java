package com.delivery.model;

/**
 * States of an order — the State pattern (GoF) in class form.
 *
 * <p>The {@link Order} context holds a reference to its current {@code OrderState}
 * and delegates every business action ({@link Order#startCooking()},
 * {@link Order#cancel()} and friends) to it. A state either performs the
 * transition — installs the next state on the context, which notifies observers —
 * or rejects the call with {@link IllegalStateException}. The abstract base denies
 * every action by default, so each concrete state overrides exactly its legal
 * transitions and illegal moves cannot corrupt the lifecycle.</p>
 *
 * <pre>
 *   CREATED -> COOKING | CANCELLED
 *   COOKING -> READY_FOR_DELIVERY | CANCELLED
 *   READY_FOR_DELIVERY -> DELIVERING | CANCELLED
 *   DELIVERING -> COMPLETED
 *   COMPLETED, CANCELLED  (terminal)
 * </pre>
 *
 * <p>States are stateless singletons — all order data stays in the context — so
 * {@link #of(OrderStatus)} merely hands out the shared instances. The
 * {@link OrderStatus} enum survives as the states' identity and persistence key
 * (the database stores its name), but the transition graph that used to be a table
 * on that enum now lives here, distributed across the state classes. Semantic
 * buttons for the UI are the {@link OrderAction} objects that
 * {@code OrderActionPolicy} bundles per role and status.</p>
 */
public abstract class OrderState {

    /** New order: waiting to be accepted into cooking. */
    public static final OrderState CREATED = new Created();

    /** The restaurant is cooking the order. */
    public static final OrderState COOKING = new Cooking();

    /** The dish is ready; a courier may pick it up. */
    public static final OrderState READY_FOR_DELIVERY = new ReadyForDelivery();

    /** A courier is on the way with the order. */
    public static final OrderState DELIVERING = new Delivering();

    /** Terminal state: the order was delivered. */
    public static final OrderState COMPLETED = new Completed();

    /** Terminal state: the order was cancelled. */
    public static final OrderState CANCELLED = new Cancelled();

    /** The singleton state object for a persisted {@link OrderStatus}. */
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

    /** The lifecycle identity of this state — the key stored in the database. */
    public abstract OrderStatus getStatus();

    /** Human-readable Russian label for the UI. */
    public String labelRu() {
        return getStatus().labelRu();
    }

    // --- Business actions ---------------------------------------------------------
    // Default behaviour: denied. A concrete state overrides exactly the actions its
    // status allows and performs the transition; everything else throws.

    /** Admin accepts the order into cooking: CREATED -> COOKING. */
    public void startCooking(Order order) {
        denied("start cooking");
    }

    /** Admin marks the finished dish as ready for pickup: COOKING -> READY_FOR_DELIVERY. */
    public void markReadyForDelivery(Order order) {
        denied("mark an order ready for delivery");
    }

    /**
     * Courier picks the order up: READY_FOR_DELIVERY -> DELIVERING. The default
     * implementation binds nobody — only {@link ReadyForDelivery} accepts it.
     */
    public void startDelivery(Order order, long courierId) {
        denied("start delivery");
    }

    /** Courier confirms the drop-off: DELIVERING -> COMPLETED. */
    public void completeDelivery(Order order) {
        denied("complete delivery");
    }

    /** Cancels the order: CREATED/COOKING/READY_FOR_DELIVERY -> CANCELLED. */
    public void cancel(Order order) {
        denied("cancel");
    }

    // --- Concrete states -----------------------------------------------------------

    /** New order: can be accepted into cooking or cancelled. */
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

    /** Cooking: can be marked ready or cancelled. */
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

    /** Ready for pickup: a courier may take it, or it can still be cancelled. */
    public static final class ReadyForDelivery extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.READY_FOR_DELIVERY;
        }

        @Override
        public void startDelivery(Order order, long courierId) {
            // Binding happens inside the same business action that moves the status.
            order.assignCourier(courierId);
            transition(order, DELIVERING);
        }

        @Override
        public void cancel(Order order) {
            transition(order, CANCELLED);
        }
    }

    /** On the way: the only way out is confirming the delivery. */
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

    /** Terminal: every action is denied. */
    public static final class Completed extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.COMPLETED;
        }
    }

    /** Terminal: every action is denied. */
    public static final class Cancelled extends OrderState {
        @Override
        public OrderStatus getStatus() {
            return OrderStatus.CANCELLED;
        }
    }

    // --- Internals -------------------------------------------------------------------

    /** Performs a transition: swaps the context's state, which notifies observers. */
    private static void transition(Order order, OrderState next) {
        order.setState(next);
    }

    /** Rejects an action that is not legal in this state. */
    private void denied(String action) {
        throw new IllegalStateException(
                "Cannot %s an order in state %s".formatted(action, getStatus()));
    }
}
