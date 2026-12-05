package com.delivery.service;

import com.delivery.model.OrderAction;
import com.delivery.model.OrderStatus;
import com.delivery.model.Role;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Role x Status -> allowed {@link OrderAction}s: the single source of truth for
 * "what may this actor do with an order right now".
 *
 * <p>Both sides consult the same matrix, so the UI can never offer something
 * the backend would reject differently:</p>
 * <ul>
 *   <li>{@code OrderController} reads {@link #allowedActions(Role, OrderStatus)} to
 *       put available actions into each order DTO — buttons are rendered from it;</li>
 *   <li>{@code OrderService} reads it to validate every incoming status update.
 *       Hiding a button is cosmetic; a handcrafted {@code fetch()} call is still
 *       checked here against the server-side session role.</li>
 * </ul>
 *
 * <p>Situational constraints (courier shift/district, courier assignment to this
 * exact order, client ownership) are <i>not</i> part of the matrix — they depend on
 * data the policy does not know and stay in {@code OrderService}. The matrix only
 * answers the role/status question.</p>
 */
public final class OrderActionPolicy {

    private static final Map<Role, Map<OrderStatus, List<OrderAction>>> MATRIX = buildMatrix();

    private OrderActionPolicy() {
    }

    /**
     * @return immutable list of actions the role may perform on an order in this status;
     *         empty for terminal statuses and roles without rights (e.g. client orders)
     */
    public static List<OrderAction> allowedActions(Role role, OrderStatus status) {
        return MATRIX.getOrDefault(role, Map.of()).getOrDefault(status, List.of());
    }

    /** True when performing {@code target} via this action is permitted for the role here. */
    public static boolean isPermitted(Role role, OrderStatus status, OrderStatus target) {
        return allowedActions(role, status).stream()
                .anyMatch(action -> action.getTargetStatus() == target);
    }

    private static Map<Role, Map<OrderStatus, List<OrderAction>>> buildMatrix() {
        Map<Role, Map<OrderStatus, List<OrderAction>>> matrix = new EnumMap<>(Role.class);

        // Клиент: только отмена собственного заказа, пока он не ушёл из CREATED.
        matrix.put(Role.CLIENT, new EnumMap<>(Map.of(
                OrderStatus.CREATED, List.of(OrderAction.CANCEL_ORDER))));

        // Админ ресторана: управляет всем жизненным циклом, кроме терминальных состояний.
        Map<OrderStatus, List<OrderAction>> admin = new EnumMap<>(OrderStatus.class);
        admin.put(OrderStatus.CREATED, List.of(
                OrderAction.START_COOKING, OrderAction.CANCEL_ORDER));
        admin.put(OrderStatus.COOKING, List.of(
                OrderAction.MARK_READY_FOR_DELIVERY, OrderAction.CANCEL_ORDER));
        admin.put(OrderStatus.READY_FOR_DELIVERY, List.of(OrderAction.CANCEL_ORDER));
        matrix.put(Role.ADMIN, admin);

        // Курьер: только своя часть пути — забрать готовый заказ и доставить свой.
        Map<OrderStatus, List<OrderAction>> courier = new EnumMap<>(OrderStatus.class);
        courier.put(OrderStatus.READY_FOR_DELIVERY, List.of(OrderAction.START_DELIVERY));
        courier.put(OrderStatus.DELIVERING, List.of(OrderAction.COMPLETE_DELIVERY));
        matrix.put(Role.COURIER, courier);

        return Map.copyOf(matrix);
    }
}