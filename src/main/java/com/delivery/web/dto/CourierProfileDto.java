package com.delivery.web.dto;

public record CourierProfileDto(long userId, long courierId, Long districtId,
                                String districtName, boolean onShift) {
}
