package com.delivery.web;

import com.delivery.service.AuthService;
import com.delivery.web.dto.LoginRequest;
import com.delivery.web.dto.LoginResponse;
import com.delivery.web.dto.UserDto;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

/**
 * Authentication endpoints: login, logout and "who am I".
 *
 * <p>Thin controller like the others: it only translates HTTP to {@link AuthService}
 * calls. Credential checking, session creation and expiry all live in the service.</p>
 */
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * POST /api/auth/login — the only endpoint that does not require a token.
     * Wrong credentials surface as AuthenticationException, which WebServer maps to 401.
     */
    public void login(Context ctx) {
        LoginRequest request = ctx.bodyAsClass(LoginRequest.class);
        AuthService.Session session = authService.login(request.username(), request.password());
        ctx.json(new LoginResponse(session.getToken(), session.getUserId(),
                session.getUsername(), session.getRole().getDbValue()));
    }

    /** GET /api/auth/me — snapshot of the authenticated user (for page restore on refresh). */
    public void me(Context ctx) {
        AuthService.Session session = Contexts.requireSession(ctx);
        ctx.json(new UserDto(session.getUserId(), session.getUsername(),
                session.getRole().getDbValue()));
    }

    /** POST /api/auth/logout — revokes the token server-side; 204 No Content. */
    public void logout(Context ctx) {
        authService.logout(Contexts.authToken(ctx));
        ctx.status(HttpStatus.NO_CONTENT);
    }
}