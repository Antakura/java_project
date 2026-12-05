package com.delivery.security;

/**
 * Thrown when a request cannot be authenticated: missing token, unknown token
 * or an expired session — and, during login, wrong username/password.
 *
 * <p>The web layer maps this exception to HTTP 401 (Unauthorized). It is kept in
 * the {@code security} package so that services depend on a domain concept, not
 * on Javalin's status codes.</p>
 */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}