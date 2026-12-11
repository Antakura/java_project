package com.delivery.web;

import com.delivery.model.Client;
import com.delivery.model.User;
import com.delivery.repository.ClientRepository;
import com.delivery.service.UserService;
import com.delivery.web.dto.ClientProfileDto;
import com.delivery.web.dto.UpdateClientProfileRequest;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;

public class UserController {

    private final UserService userService;
    private final ClientRepository clientRepository;

    public UserController(UserService userService, ClientRepository clientRepository) {
        this.userService = userService;
        this.clientRepository = clientRepository;
    }

    public void getClientProfile(Context ctx) {
        long userId = currentUserId(ctx);
        User user = userService.getUserById(userId);
        Client client = clientRepository.findByIdUser(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Client profile not found for user " + userId));
        ctx.json(toProfileDto(user, client));
    }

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
