package com.delivery.model;

/**
 * A semantic business action an actor may perform on an order.
 *
 * <p><b>Class hierarchy instead of an enum.</b> Each action is an object now: an
 * abstract {@code OrderAction} base plus one concrete subclass per action. The
 * former enum constants became static instances of the same names
 * ({@link #START_COOKING}, {@link #CANCEL_ORDER} and friends), so callers read
 * exactly as before; {@link #getName()} returns the old constant name, which the
 * frontend matches on when styling buttons.</p>
 *
 * <p><b>How this fits the State pattern.</b> An action is a named transition of
 * the order lifecycle, but it carries no execution logic of its own: the machine
 * itself lives in the {@link OrderState} hierarchy (State pattern, GoF). When a
 * caller asks the {@link Order} to perform an action — through its semantic
 * methods {@code startCooking()}, {@code cancel()} and friends — the order
 * delegates to its current state object, which either applies the transition to
 * {@link #getTargetStatus()} or rejects the call. {@code OrderActionPolicy} and
 * the UI use {@link #getTargetStatus()} and {@link #getLabelRu()} to offer and
 * validate buttons; the backend re-validates every performed action no matter
 * what the UI showed.</p>
 */
public abstract class OrderAction {

    /** Admin accepts the order into cooking: CREATED -> COOKING. */
    public static final OrderAction START_COOKING = new StartCooking();

    /** Admin marks the finished order as ready for a courier: COOKING -> READY_FOR_DELIVERY. */
    public static final OrderAction MARK_READY_FOR_DELIVERY = new MarkReadyForDelivery();

    /** Courier starts delivering the order: READY_FOR_DELIVERY -> DELIVERING. */
    public static final OrderAction START_DELIVERY = new StartDelivery();

    /** Courier confirms the delivery: DELIVERING -> COMPLETED. */
    public static final OrderAction COMPLETE_DELIVERY = new CompleteDelivery();

    /** Cancel the order: CREATED/COOKING/READY_FOR_DELIVERY -> CANCELLED. */
    public static final OrderAction CANCEL_ORDER = new CancelOrder();

    /** Stable action key — the former enum constant name ("CANCEL_ORDER" and friends). */
    private final String name;
    /** Status the order moves to when this action is performed. */
    private final OrderStatus targetStatus;
    /** Russian button label for the frontend. */
    private final String labelRu;

    protected OrderAction(String name, OrderStatus targetStatus, String labelRu) {
        this.name = name;
        this.targetStatus = targetStatus;
        this.labelRu = labelRu;
    }

    /** Stable action key, identical to the former enum constant name. */
    public String getName() {
        return name;
    }

    /** Status the order moves to when this action is performed. */
    public OrderStatus getTargetStatus() {
        return targetStatus;
    }

    /** Russian button label for the frontend. */
    public String getLabelRu() {
        return labelRu;
    }

    @Override
    public String toString() {
        return name;
    }

    // --- Concrete actions: one subclass per action, bound to its transition --------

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
