package com.delivery.web;

import com.delivery.service.AuthService;
import com.delivery.web.dto.LoginRequest;
import com.delivery.web.dto.LoginResponse;
import com.delivery.web.dto.UserDto;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public void login(Context ctx) {
        LoginRequest request = ctx.bodyAsClass(LoginRequest.class);
        AuthService.Session session = authService.login(request.username(), request.password());
        ctx.json(new LoginResponse(session.getToken(), session.getUserId(),
                session.getUsername(), session.getRole().getDbValue()));
    }

    public void me(Context ctx) {
        AuthService.Session session = Contexts.requireSession(ctx);
        ctx.json(new UserDto(session.getUserId(), session.getUsername(),
                session.getRole().getDbValue()));
    }

    public void logout(Context ctx) {
        authService.logout(Contexts.authToken(ctx));
        ctx.status(HttpStatus.NO_CONTENT);
    }
}
