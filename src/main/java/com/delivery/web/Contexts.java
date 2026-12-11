package com.delivery.web;

import com.delivery.security.AuthenticationException;
import com.delivery.service.AuthService;
import io.javalin.http.Context;

public final class Contexts {

    public static final String SESSION_ATTRIBUTE = "session";
    public static final String AUTH_HEADER = "X-Auth-Token";

    private Contexts() {
    }

    public static long pathId(Context ctx, String name) {
        return Long.parseLong(ctx.pathParam(name));
    }

    public static String authToken(Context ctx) {
        return ctx.header(AUTH_HEADER);
    }

    public static AuthService.Session requireSession(Context ctx) {
        Object session = ctx.attribute(SESSION_ATTRIBUTE);
        if (session == null) {
            throw new AuthenticationException("Authentication required");
        }
        return (AuthService.Session) session;
    }

    public static long currentUserId(Context ctx) {
        return requireSession(ctx).getUserId();
    }
}
