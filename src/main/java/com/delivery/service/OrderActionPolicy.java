package com.delivery.service;

import com.delivery.model.OrderAction;
import com.delivery.model.OrderStatus;
import com.delivery.model.Role;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class OrderActionPolicy {

    private static final Map<Role, Map<OrderStatus, List<OrderAction>>> MATRIX = buildMatrix();

    private OrderActionPolicy() {
    }

    public static List<OrderAction> allowedActions(Role role, OrderStatus status) {
        return MATRIX.getOrDefault(role, Map.of()).getOrDefault(status, List.of());
    }

    public static boolean isPermitted(Role role, OrderStatus status, OrderStatus target) {
        return allowedActions(role, status).stream()
                .anyMatch(action -> action.getTargetStatus() == target);
    }

    private static Map<Role, Map<OrderStatus, List<OrderAction>>> buildMatrix() {
        Map<Role, Map<OrderStatus, List<OrderAction>>> matrix = new EnumMap<>(Role.class);

        matrix.put(Role.CLIENT, new EnumMap<>(Map.of(
                OrderStatus.CREATED, List.of(OrderAction.CANCEL_ORDER))));

        Map<OrderStatus, List<OrderAction>> admin = new EnumMap<>(OrderStatus.class);
        admin.put(OrderStatus.CREATED, List.of(
                OrderAction.START_COOKING, OrderAction.CANCEL_ORDER));
        admin.put(OrderStatus.COOKING, List.of(
                OrderAction.MARK_READY_FOR_DELIVERY, OrderAction.CANCEL_ORDER));
        admin.put(OrderStatus.READY_FOR_DELIVERY, List.of(OrderAction.CANCEL_ORDER));
        matrix.put(Role.ADMIN, admin);

        Map<OrderStatus, List<OrderAction>> courier = new EnumMap<>(OrderStatus.class);
        courier.put(OrderStatus.READY_FOR_DELIVERY, List.of(OrderAction.START_DELIVERY));
        courier.put(OrderStatus.DELIVERING, List.of(OrderAction.COMPLETE_DELIVERY));
        matrix.put(Role.COURIER, courier);

        return Map.copyOf(matrix);
    }
}
