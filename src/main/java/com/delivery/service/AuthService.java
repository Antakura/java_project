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

/**
 * Application-level authentication: issues opaque session tokens and resolves them back.
 *
 * <h2>Design: token store, not HTTP sessions</h2>
 * The client logs in once ({@link #login}) and receives an opaque random token; every
 * subsequent request carries it in the {@code X-Auth-Token} header. The server keeps a
 * {@code token -> Session} map in memory.
 *
 * <p><b>Why in-memory?</b> This is a deliberate, documented compromise consistent with
 * the rest of the project (the shopping cart is also stored in memory): no external
 * session store, zero new dependencies, and the whole flow stays readable for the course.
 * A production system would put sessions in Redis or sign JWTs so several server
 * instances could share them. The blast radius here: restarting the server logs everyone out.</p>
 *
 * <h2>Why opaque tokens instead of encoding data into them?</h2>
 * A {@link UUID} token carries no information — losing it (DB wipe, restart) simply
 * invalidates sessions, and the server can revoke a session instantly in {@link #logout}.
 * Self-contained tokens (JWT-style) cannot be revoked without extra infrastructure.
 *
 * <h2>Encapsulation</h2>
 * Password verification is delegated to {@link PasswordHasher}; this class only knows
 * "credentials are correct or not". Sessions are immutable snapshots of the user —
 * a role change would require re-login, which keeps authorization checks simple and safe.
 */
public class AuthService {

    /** Sessions live for one hour; long enough for a demo, short enough to limit token theft damage. */
    private static final long SESSION_TTL_MILLIS = TimeUnit.MINUTES.toMillis(60);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    /** token -> session. ConcurrentHashMap because Javalin serves requests on multiple threads. */
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    /**
     * Verifies credentials and starts a session.
     *
     * <p>Note: the same error message for "no such user" and "wrong password" is intentional —
     * it does not let an attacker enumerate valid logins.</p>
     *
     * @return the freshly created session (carries the token for the client)
     * @throws AuthenticationException if username/password do not match
     */
    public Session login(String username, String password) {
        Optional<User> found = userRepository.findByUsername(username);

        // matches() also guards against nulls; unknown user -> always false.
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

    /**
     * Resolves a request token into its session.
     *
     * <p>Expired sessions are removed lazily (on first access) — no background thread needed.</p>
     *
     * @throws AuthenticationException if the token is missing, unknown or expired
     */
    public Session resolve(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthenticationException("Authentication required");
        }
        Session session = sessions.get(token);
        if (session == null) {
            throw new AuthenticationException("Unknown or revoked session token");
        }
        if (session.isExpired()) {
            sessions.remove(token, session); // remove(key, value): don't delete a fresh re-login race
            throw new AuthenticationException("Session has expired, please log in again");
        }
        return session;
    }

    /** Ends the session server-side; further requests with this token get 401. */
    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /**
     * Immutable snapshot of an authenticated user for the lifetime of a session.
     * Being immutable, it can be freely shared between request threads and cached in
     * the request context without synchronization concerns.
     */
    public static final class Session {
        /** The opaque token itself; included so login() can return everything at once. */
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

        /** Role taken from the session, never from client input — that is the whole point. */
        public Role getRole() {
            return role;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
}