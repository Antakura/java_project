package com.delivery.web.dto;

public record RestaurantDto(long id, String name, String address,
                            long districtId, String districtName) {
}
