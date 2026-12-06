package com.delivery.model;

/**
 * A semantic business action an actor may perform on an order.
 *
 * <p>Actions — not raw statuses — are what the UI offers and what the policy
 * grants: each action bundles a target status with a human-readable label, so
 * the frontend can render a button per allowed action without knowing the
 * lifecycle graph. The backend re-validates every performed action against
 * {@code OrderActionPolicy}, no matter what the UI showed.</p>
 */
public enum OrderAction {

    /** Admin accepts the order into cooking: CREATED -> COOKING. */
    START_COOKING(OrderStatus.COOKING, "Готовится"),

    /** Admin marks the finished order as ready for a courier: COOKING -> READY_FOR_DELIVERY. */
    MARK_READY_FOR_DELIVERY(OrderStatus.READY_FOR_DELIVERY, "Готов к доставке"),

    /** Courier starts delivering the order: READY_FOR_DELIVERY -> DELIVERING. */
    START_DELIVERY(OrderStatus.DELIVERING, "Забрал заказ"),

    /** Courier confirms the delivery: DELIVERING -> COMPLETED. */
    COMPLETE_DELIVERY(OrderStatus.COMPLETED, "Доставлен"),

    /** Cancel the order: CREATED/COOKING/READY_FOR_DELIVERY -> CANCELLED. */
    CANCEL_ORDER(OrderStatus.CANCELLED, "Отменить заказ");

    private final OrderStatus targetStatus;
    private final String labelRu;

    OrderAction(OrderStatus targetStatus, String labelRu) {
        this.targetStatus = targetStatus;
        this.labelRu = labelRu;
    }

    /** Status the order moves to when this action is performed. */
    public OrderStatus getTargetStatus() {
        return targetStatus;
    }

    /** Russian button label for the frontend. */
    public String getLabelRu() {
        return labelRu;
    }
}