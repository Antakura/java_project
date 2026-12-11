package com.delivery.web.dto;

import java.util.List;

public record OrderDto(long id, long clientId, String clientName,
                       long restaurantId, String restaurantName, Long courierId,
                       String status, String statusLabelRu, double totalPrice,
                       String deliveryAddress, String createdAt,
                       List<OrderItemDto> items,
                       List<OrderActionDto> availableActions) {
}
