package com.delivery.model;

public enum OrderStatus {
    CREATED,
    COOKING,
    READY_FOR_DELIVERY,
    DELIVERING,
    COMPLETED,
    CANCELLED;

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
