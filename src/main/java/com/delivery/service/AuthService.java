package com.delivery.service;

import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.UserRepository;
import com.delivery.security.AuthenticationException;
import com.delivery.security.PasswordHasher;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class AuthService {

    private static final long SESSION_TTL_MILLIS = TimeUnit.MINUTES.toMillis(60);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public Session login(String username, String password) {
        Optional<User> found = userRepository.findByUsername(username);

        boolean credentialsOk = found
                .map(u -> passwordHasher.matches(password, u.getPasswordSalt(), u.getPasswordHash()))
                .orElse(false);

        if (!credentialsOk) {
            throw new AuthenticationException("Invalid username or password");
        }

        User user = found.get();
        String token = UUID.randomUUID().toString();
        Session session = new Session(token, user.getId(), user.getUsername(), user.getRole(),
                System.currentTimeMillis() + SESSION_TTL_MILLIS);
        sessions.put(token, session);
        return session;
    }

    public Session resolve(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthenticationException("Authentication required");
        }
        Session session = sessions.get(token);
        if (session == null) {
            throw new AuthenticationException("Unknown or revoked session token");
        }
        if (session.isExpired()) {
            sessions.remove(token, session);
            throw new AuthenticationException("Session has expired, please log in again");
        }
        return session;
    }

    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    public static final class Session {
        private final String token;
        private final long userId;
        private final String username;
        private final Role role;
        private final long expiresAtMillis;

        Session(String token, long userId, String username, Role role, long expiresAtMillis) {
            this.token = token;
            this.userId = userId;
            this.username = username;
            this.role = role;
            this.expiresAtMillis = expiresAtMillis;
        }

        public String getToken() {
            return token;
        }

        public long getUserId() {
            return userId;
        }

        public String getUsername() {
            return username;
        }

        public Role getRole() {
            return role;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
}
