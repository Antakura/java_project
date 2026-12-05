package com.delivery.web;

import com.delivery.security.AuthenticationException;
import com.delivery.service.AuthService;
import io.javalin.http.Context;

/**
 * Small shared helpers for Javalin handlers (DRY).
 */
public final class Contexts {

    /** Key under which the auth filter stores the resolved session in the request context. */
    public static final String SESSION_ATTRIBUTE = "session";
    /** Header carrying the opaque session token issued by POST /api/auth/login. */
    public static final String AUTH_HEADER = "X-Auth-Token";

    private Contexts() {
    }

    /** Reads a path parameter and parses it as a {@code long} entity id. */
    public static long pathId(Context ctx, String name) {
        return Long.parseLong(ctx.pathParam(name));
    }

    /** Raw token from the request header (may be null; used by logout). */
    public static String authToken(Context ctx) {
        return ctx.header(AUTH_HEADER);
    }

    /**
     * The authenticated session for this request, placed there by the {@code before("/api/*")}
     * filter in {@link WebServer}. Throws 401 if absent — controllers must never trust
     * user-supplied ids instead.
     */
    public static AuthService.Session requireSession(Context ctx) {
        Object session = ctx.attribute(SESSION_ATTRIBUTE);
        if (session == null) {
            throw new AuthenticationException("Authentication required");
        }
        return (AuthService.Session) session;
    }

    /** Convenience: the id of the authenticated user. */
    public static long currentUserId(Context ctx) {
        return requireSession(ctx).getUserId();
    }
}