package com.delivery.service;

import com.delivery.model.OrderAction;
import com.delivery.model.OrderStatus;
import com.delivery.model.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the full Role x Status matrix (3 roles x 6 statuses) plus the business
 * rule from the spec: a client may cancel ONLY while the order is CREATED.
 */
class OrderActionPolicyTest {

    @Test
    void clientCanOnlyCancelCreatedOrders() {
        // Единственная разрешённая операция клиента — отмена, и только в CREATED.
        assertEquals(List.of(OrderAction.CANCEL_ORDER),
                OrderActionPolicy.allowedActions(Role.CLIENT, OrderStatus.CREATED));

        // В COOKING/READY клиент уже не может ни отменить, что-то ещё делать.
        assertTrue(OrderActionPolicy.allowedActions(Role.CLIENT, OrderStatus.COOKING).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.CLIENT, OrderStatus.READY_FOR_DELIVERY).isEmpty());
    }

    @Test
    void clientHasNoRightsInTerminalAndDeliveryStates() {
        for (OrderStatus status : List.of(
                OrderStatus.DELIVERING, OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
            assertTrue(OrderActionPolicy.allowedActions(Role.CLIENT, status).isEmpty(),
                    "Client must have no actions in " + status);
            assertFalse(OrderActionPolicy.isPermitted(Role.CLIENT, status, OrderStatus.CANCELLED),
                    "Client cancel must not be permitted in " + status);
        }
    }

    @Test
    void adminManagesTheWholeLifecycleExceptTerminalStates() {
        assertEquals(List.of(OrderAction.START_COOKING, OrderAction.CANCEL_ORDER),
                OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.CREATED));
        assertEquals(List.of(OrderAction.MARK_READY_FOR_DELIVERY, OrderAction.CANCEL_ORDER),
                OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.COOKING));
        assertEquals(List.of(OrderAction.CANCEL_ORDER),
                OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.READY_FOR_DELIVERY));

        // Terminal states: nothing left to do.
        assertTrue(OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.DELIVERING).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.COMPLETED).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.ADMIN, OrderStatus.CANCELLED).isEmpty());
    }

    @Test
    void courierOnlyTakesReadyOrdersAndCompletesDeliveries() {
        assertEquals(List.of(OrderAction.START_DELIVERY),
                OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.READY_FOR_DELIVERY));
        assertEquals(List.of(OrderAction.COMPLETE_DELIVERY),
                OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.DELIVERING));

        // Курьер не управляет кухней и не отменяет заказы.
        assertTrue(OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.CREATED).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.COOKING).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.COMPLETED).isEmpty());
        assertTrue(OrderActionPolicy.allowedActions(Role.COURIER, OrderStatus.CANCELLED).isEmpty());
    }

    @Test
    void isPermittedMirrorsAllowedActionsForEveryCombination() {
        for (Role role : Role.values()) {
            for (OrderStatus status : OrderStatus.values()) {
                List<OrderAction> actions = OrderActionPolicy.allowedActions(role, status);
                for (OrderStatus target : OrderStatus.values()) {
                    boolean expected = actions.stream()
                            .anyMatch(a -> a.getTargetStatus() == target);
                    assertEquals(expected, OrderActionPolicy.isPermitted(role, status, target),
                            () -> "isPermitted mismatch for %s in %s toward %s"
                                    .formatted(role, status, target));
                }
            }
        }
    }

    @Test
    void everyMatrixTransitionIsLegalInOrderStatusMachine() {
        // Policy must never offer an action the state machine forbids —
        // otherwise the UI would show a button that always fails with 409.
        for (Role role : Role.values()) {
            for (OrderStatus status : OrderStatus.values()) {
                for (OrderAction action : OrderActionPolicy.allowedActions(role, status)) {
                    assertTrue(status.canTransitionTo(action.getTargetStatus()),
                            () -> "Illegal action offered: %s from %s to %s"
                                    .formatted(action, status, action.getTargetStatus()));
                }
            }
        }
    }

    @Test
    void terminalStatusesOfferNoActionsForAnyone() {
        for (OrderStatus terminal : List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
            for (Role role : Role.values()) {
                assertTrue(OrderActionPolicy.allowedActions(role, terminal).isEmpty(),
                        "Terminal status %s must not offer actions to %s".formatted(terminal, role));
            }
        }
    }
}