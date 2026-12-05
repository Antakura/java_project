package com.delivery.security;

/**
 * Thrown when the caller is authenticated (a valid session exists) but their role
 * does not grant permission for the requested operation — e.g. a client trying to
 * change product prices.
 *
 * <p>The web layer maps this exception to HTTP 403 (Forbidden), which is distinct
 * from {@link AuthenticationException} → 401: "who are you" vs "what may you do".</p>
 */
public class AuthorizationException extends RuntimeException {

    public AuthorizationException(String message) {
        super(message);
    }
}