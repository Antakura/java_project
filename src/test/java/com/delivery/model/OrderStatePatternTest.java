package com.delivery.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Direct coverage of the State pattern (tabular form) declared on {@link OrderStatus}
 * and its enforcement inside {@link Order#changeStatus(OrderStatus)}.
 *
 * <p>Since {@code OrderService} validates role x status permissions with
 * {@code OrderActionPolicy} before touching the state machine, illegal transitions are
 * normally rejected earlier (403). These tests call the model directly — bypassing any
 * service layer — so the transition map itself stays under test as the last line of
 * defense against a handcrafted request.</p>
 */
class OrderStatePatternTest {

    /** A minimal valid order: one line, positive price, non-blank address. */
    private static Order newOrder() {
        return Order.create(1L, 2L, 100.0, "Moscow, Arbat St, 1",
                List.of(OrderItem.of(0, 5, 1, 100.0)));
    }

    @Test
    void legalTransitionsMatchTheDocumentedLifecycle() {
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.COOKING));
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.COOKING.canTransitionTo(OrderStatus.READY_FOR_DELIVERY));
        assertTrue(OrderStatus.COOKING.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.READY_FOR_DELIVERY.canTransitionTo(OrderStatus.DELIVERING));
        assertTrue(OrderStatus.READY_FOR_DELIVERY.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.DELIVERING.canTransitionTo(OrderStatus.COMPLETED));
    }

    @Test
    void illegalTransitionsAreNotDeclaredOnTheMap() {
        // Skipping steps and moving backwards are never legal...
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.DELIVERING),
                "CREATED -> DELIVERING skips two states");
        assertFalse(OrderStatus.COOKING.canTransitionTo(OrderStatus.DELIVERING),
                "COOKING -> DELIVERING skips READY_FOR_DELIVERY");
        assertFalse(OrderStatus.READY_FOR_DELIVERY.canTransitionTo(OrderStatus.COMPLETED),
                "READY_FOR_DELIVERY -> COMPLETED skips DELIVERING");
        assertFalse(OrderStatus.COOKING.canTransitionTo(OrderStatus.CREATED));
        // ...and an order picked up by a courier can no longer be cancelled.
        assertFalse(OrderStatus.DELIVERING.canTransitionTo(OrderStatus.CANCELLED));

        for (OrderStatus target : OrderStatus.values()) {
            assertFalse(OrderStatus.COMPLETED.canTransitionTo(target),
                    "COMPLETED is terminal but offers " + target);
            assertFalse(OrderStatus.CANCELLED.canTransitionTo(target),
                    "CANCELLED is terminal but offers " + target);
        }
    }

    @Test
    void changeStatusWalksTheHappyPathThroughEveryState() {
        Order order = newOrder();
        assertEquals(OrderStatus.CREATED, order.getStatus());

        assertDoesNotThrow(() -> order.changeStatus(OrderStatus.COOKING));
        assertEquals(OrderStatus.COOKING, order.getStatus());
        assertDoesNotThrow(() -> order.changeStatus(OrderStatus.READY_FOR_DELIVERY));
        assertEquals(OrderStatus.READY_FOR_DELIVERY, order.getStatus());
        assertDoesNotThrow(() -> order.changeStatus(OrderStatus.DELIVERING));
        assertEquals(OrderStatus.DELIVERING, order.getStatus());
        assertDoesNotThrow(() -> order.changeStatus(OrderStatus.COMPLETED));
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void changeStatusRejectsIllegalMovesWithIllegalState() {
        Order order = newOrder();
        // A direct call that bypasses every service-layer check must still be stopped
        // by the state machine itself: this is the last line of defense.
        assertThrows(IllegalStateException.class, () -> order.changeStatus(OrderStatus.DELIVERING));
        assertEquals(OrderStatus.CREATED, order.getStatus(), "Failed move must not mutate state");
    }

    @Test
    void changingToTheCurrentStateIsANoOp() {
        Order order = newOrder();
        assertDoesNotThrow(() -> order.changeStatus(OrderStatus.CREATED));
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }
}