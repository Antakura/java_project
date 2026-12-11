package com.delivery.service;

import com.delivery.model.Client;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.UserRepository;

import java.util.List;

public class UserService {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public UserService(UserRepository userRepository, ClientRepository clientRepository) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    public User getUserById(long userId) {
        return ServiceGuards.requireUser(userRepository, userId);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Client updateClientProfile(long actorUserId, String newUsername,
                                      String phone, String address) {
        User user = getUserById(actorUserId);
        if (user.getRole() != Role.CLIENT) {
            throw new IllegalStateException("Only clients can edit their profile");
        }
        Client client = ServiceGuards.requireClientProfile(clientRepository, user.getId());

        if (newUsername != null && !newUsername.isBlank()) {
            String trimmed = newUsername.trim();
            userRepository.findByUsername(trimmed).ifPresent(existing -> {
                if (existing.getId() != user.getId()) {
                    throw new IllegalArgumentException("Username is already taken: " + trimmed);
                }
            });
            user.updateUsername(trimmed);
            userRepository.save(user);
        }

        client.updatePhone(phone);
        client.updateDefaultAddress(address);
        clientRepository.save(client);
        return client;
    }
}
