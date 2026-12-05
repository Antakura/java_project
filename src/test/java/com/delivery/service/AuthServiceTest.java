package com.delivery.service;

import com.delivery.db.DatabaseManager;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.UserRepository;
import com.delivery.repository.impl.SqliteUserRepository;
import com.delivery.security.AuthenticationException;
import com.delivery.security.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for token-based authentication over a real in-memory SQLite database.
 * Unlike OrderServiceTest (which stores dummy hash/salt because it never verifies
 * passwords), every user here is registered through the production {@link PasswordHasher},
 * so login exercises the full salted-verification path.
 */
class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordHasher passwordHasher;
    private AuthService authService;

    private User clientUser;
    private String clientPassword = "123456";

    @BeforeEach
    void setUp() {
        DatabaseManager db = new DatabaseManager("jdbc:sqlite::memory:");
        userRepository = new SqliteUserRepository(db.getConnection());
        passwordHasher = new PasswordHasher();
        authService = new AuthService(userRepository, passwordHasher);

        PasswordHasher.HashedPassword hashed = passwordHasher.hash(clientPassword);
        clientUser = new User("Ivan Ivanov", hashed.hashHex(), hashed.saltHex(), Role.CLIENT);
        userRepository.save(clientUser);
    }

    private void registerUser(String username, String rawPassword, Role role) {
        PasswordHasher.HashedPassword hashed = passwordHasher.hash(rawPassword);
        User user = new User(username, hashed.hashHex(), hashed.saltHex(), role);
        userRepository.save(user);
    }

    @Test
    void loginWithCorrectCredentialsReturnsUsableSession() {
        AuthService.Session session = authService.login("Ivan Ivanov", clientPassword);

        AuthService.Session resolved = authService.resolve(session.getToken());
        assertEquals(clientUser.getId(), resolved.getUserId());
        assertEquals("Ivan Ivanov", resolved.getUsername());
        assertEquals(Role.CLIENT, resolved.getRole(), "role must come from the database row");
    }

    @Test
    void everyLoginIssuesADistinctToken() {
        String first = authService.login("Ivan Ivanov", clientPassword).getToken();
        String second = authService.login("Ivan Ivanov", clientPassword).getToken();

        assertNotEquals(first, second);
        // Both sessions stay valid — tokens are independent.
        assertEquals(clientUser.getId(), authService.resolve(second).getUserId());
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        AuthenticationException error =
                assertThrows(AuthenticationException.class, () -> authService.login("Ivan Ivanov", "wrong"));

        // Message must not reveal whether the username exists (anti user-enumeration).
        assertEquals("Invalid username or password", error.getMessage());
    }

    @Test
    void loginWithUnknownUserGivesTheSameErrorAsWrongPassword() {
        AuthenticationException unknown =
                assertThrows(AuthenticationException.class, () -> authService.login("ghost", "123456"));
        AuthenticationException wrongPassword =
                assertThrows(AuthenticationException.class, () -> authService.login("Ivan Ivanov", "wrong"));

        assertEquals(unknown.getMessage(), wrongPassword.getMessage());
    }

    @Test
    void logoutRevokesTheToken() {
        String token = authService.login("Ivan Ivanov", clientPassword).getToken();

        authService.logout(token);

        assertThrows(AuthenticationException.class, () -> authService.resolve(token));
    }

    @Test
    void resolveRejectsMissingAndUnknownTokens() {
        assertThrows(AuthenticationException.class, () -> authService.resolve(null));
        assertThrows(AuthenticationException.class, () -> authService.resolve(""));
        assertThrows(AuthenticationException.class, () -> authService.resolve("not-a-real-token"));
    }

    @Test
    void sessionRoleReflectsDatabaseRoleOfEachUserType() {
        registerUser("Courier Courierov", "wheels123", Role.COURIER);
        registerUser("Admin Adminov", "admin123", Role.ADMIN);

        assertEquals(Role.COURIER, authService.login("Courier Courierov", "wheels123").getRole());
        assertEquals(Role.ADMIN, authService.login("Admin Adminov", "admin123").getRole());
    }
}