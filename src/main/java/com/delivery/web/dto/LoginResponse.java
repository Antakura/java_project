package com.delivery.web.dto;

public record LoginResponse(String token, long userId, String username, String role) {
}
