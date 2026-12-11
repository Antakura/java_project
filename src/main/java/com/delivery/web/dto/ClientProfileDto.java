package com.delivery.web.dto;

public record ClientProfileDto(long userId, long clientId, String username,
                               String phone, String defaultAddress) {
}
