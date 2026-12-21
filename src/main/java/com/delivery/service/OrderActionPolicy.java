package com.delivery.service;

import com.delivery.model.OrderAction;
import com.delivery.model.Role;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class OrderActionPolicy {

    private static final Map<Role, Map<String, List<OrderAction>>> MATRIX = buildMatrix();

    private OrderActionPolicy() {
    }

    public static List<OrderAction> allowedActions(Role role, String statusName) {
        return MATRIX.getOrDefault(role, Map.of()).getOrDefault(statusName, List.of());
    }

    public static boolean isPermitted(Role role, String statusName, String targetName) {
        return allowedActions(role, statusName).stream()
                .anyMatch(action -> action.getTargetStatusName().equals(targetName));
    }

    private static Map<Role, Map<String, List<OrderAction>>> buildMatrix() {
        Map<Role, Map<String, List<OrderAction>>> matrix = new EnumMap<>(Role.class);

        matrix.put(Role.CLIENT, Map.of(
                "CREATED", List.of(OrderAction.CANCEL_ORDER)));

        matrix.put(Role.ADMIN, Map.of(
                "CREATED", List.of(OrderAction.START_COOKING, OrderAction.CANCEL_ORDER),
                "COOKING", List.of(OrderAction.MARK_READY_FOR_DELIVERY, OrderAction.CANCEL_ORDER),
                "READY_FOR_DELIVERY", List.of(OrderAction.CANCEL_ORDER)));

        matrix.put(Role.COURIER, Map.of(
                "READY_FOR_DELIVERY", List.of(OrderAction.START_DELIVERY),
                "DELIVERING", List.of(OrderAction.COMPLETE_DELIVERY)));

        return Map.copyOf(matrix);
    }
}
