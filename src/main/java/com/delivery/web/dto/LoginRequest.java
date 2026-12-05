package com.delivery.web.dto;

/** Request body of POST /api/auth/login. */
public record LoginRequest(String username, String password) {
}