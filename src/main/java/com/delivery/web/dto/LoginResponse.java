package com.delivery.web.dto;

/**
 * Successful login response: the session token plus a snapshot of who just logged in,
 * so the frontend needs no extra round-trip to render the header.
 */
public record LoginResponse(String token, long userId, String username, String role) {
}