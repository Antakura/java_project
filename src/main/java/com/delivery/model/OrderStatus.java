package com.delivery.model;

/**
 * Lifecycle identities (keys) of an order.
 *
 * <p>The transition graph that used to live here as a per-status successor table
 * moved into the State pattern class hierarchy {@link OrderState}: every state is
 * an object there, and it is the state that decides which business actions an
 * order accepts right now and where it moves afterwards. This enum stays as the
 * stable identity of a state — the name of a constant is what the {@code status}
 * column in the database stores, and what DTOs and error messages refer to.</p>
 *
 * <pre>
 *   CREATED -> COOKING | CANCELLED
 *   COOKING -> READY_FOR_DELIVERY | CANCELLED
 *   READY_FOR_DELIVERY -> DELIVERING | CANCELLED
 *   DELIVERING -> COMPLETED
 *   COMPLETED, CANCELLED  (terminal)
 * </pre>
 */
public enum OrderStatus {
    CREATED,
    COOKING,
    READY_FOR_DELIVERY,
    DELIVERING,
    COMPLETED,
    CANCELLED;

    /** Human-readable Russian label for the UI. */
    public String labelRu() {
        return switch (this) {
            case CREATED -> "Создан";
            case COOKING -> "Готовится";
            case READY_FOR_DELIVERY -> "Готов к выдаче";
            case DELIVERING -> "В доставке";
            case COMPLETED -> "Доставлен";
            case CANCELLED -> "Отменён";
        };
    }
}
