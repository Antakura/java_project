package com.delivery.web.dto;

import java.util.List;

/**
 * An order for the UI, with denormalized names (client, restaurant) so the
 * frontend does not need extra round-trips. Internal ids are kept — they are
 * needed to call status updates and history endpoints.
 *
 * @param availableActions actions the <b>current viewer</b> may perform right now,
 *                         computed by {@code OrderActionPolicy} from the session role
 *                         and this order's status. The UI renders exactly these
 *                         buttons — nothing else. Empty when the viewer can only look
 *                         (e.g. a client whose order is already cooking).
 */
public record OrderDto(long id, long clientId, String clientName,
                       long restaurantId, String restaurantName, Long courierId,
                       String status, String statusLabelRu, double totalPrice,
                       String deliveryAddress, String createdAt,
                       List<OrderItemDto> items,
                       List<OrderActionDto> availableActions) {
}
