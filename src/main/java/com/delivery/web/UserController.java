package com.delivery.web;

import com.delivery.model.Client;
import com.delivery.model.User;
import com.delivery.repository.ClientRepository;
import com.delivery.service.UserService;
import com.delivery.web.dto.ClientProfileDto;
import com.delivery.web.dto.UpdateClientProfileRequest;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;

/**
 * Client profile endpoints. The profile owner is always the authenticated user,
 * so paths use a fixed "/me" segment instead of {userId} — there is nothing to
 * spoof and no cross-user access check needed here at all.
 *
 * <p>Controllers are thin by design (Layered Architecture): they translate HTTP
 * to service calls and domain objects to DTOs — no business rules here.</p>
 */
public class UserController {

    private final UserService userService;
    private final ClientRepository clientRepository;

    public UserController(UserService userService, ClientRepository clientRepository) {
        this.userService = userService;
        this.clientRepository = clientRepository;
    }

    /** GET /api/clients/me — the session user's client profile. */
    public void getClientProfile(Context ctx) {
        long userId = currentUserId(ctx);
        User user = userService.getUserById(userId);
        Client client = clientRepository.findByIdUser(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Client profile not found for user " + userId));
        ctx.json(toProfileDto(user, client));
    }

    /** PUT /api/clients/me/profile — rename / phone / address. */
    public void updateProfile(Context ctx) {
        long userId = currentUserId(ctx);
        UpdateClientProfileRequest request = ctx.bodyAsClass(UpdateClientProfileRequest.class);
        Client updated = userService.updateClientProfile(
                userId, request.username(), request.phone(), request.address());
        User user = userService.getUserById(userId);
        ctx.json(toProfileDto(user, updated));
    }

    private ClientProfileDto toProfileDto(User user, Client client) {
        return new ClientProfileDto(user.getId(), client.getId(), user.getUsername(),
                client.getPhone(), client.getDefaultAddress());
    }
}