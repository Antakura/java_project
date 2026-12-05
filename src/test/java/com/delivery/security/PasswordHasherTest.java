package com.delivery.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for salted password hashing. The key property under test:
 * identical passwords must NOT produce identical database digests — that is
 * the whole reason the salt exists.
 */
class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void samePasswordGetsDifferentSaltAndDigestForEveryUser() {
        PasswordHasher.HashedPassword first = hasher.hash("123456");
        PasswordHasher.HashedPassword second = hasher.hash("123456");

        assertNotEquals(first.saltHex(), second.saltHex(), "salts must be unique per user");
        assertNotEquals(first.hashHex(), second.hashHex(),
                "identical passwords must not share a digest");
    }

    @Test
    void correctPasswordMatches() {
        PasswordHasher.HashedPassword hashed = hasher.hash("admin123");

        assertTrue(hasher.matches("admin123", hashed.saltHex(), hashed.hashHex()));
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        PasswordHasher.HashedPassword hashed = hasher.hash("admin123");

        assertFalse(hasher.matches("Admin123", hashed.saltHex(), hashed.hashHex()));
        assertFalse(hasher.matches("", hashed.saltHex(), hashed.hashHex()));
    }

    @Test
    void hashOfAnotherUserDoesNotVerify() {
        PasswordHasher.HashedPassword alice = hasher.hash("secret");
        PasswordHasher.HashedPassword bob = hasher.hash("secret");

        // Bob's password verified against Alice's row must fail (salt mismatch).
        assertFalse(hasher.matches("secret", alice.saltHex(), bob.hashHex()));
    }

    @Test
    void nullArgumentsNeverMatch() {
        PasswordHasher.HashedPassword hashed = hasher.hash("123456");

        assertFalse(hasher.matches(null, hashed.saltHex(), hashed.hashHex()));
        assertFalse(hasher.matches("123456", null, hashed.hashHex()));
        assertFalse(hasher.matches("123456", hashed.saltHex(), null));
    }

    @Test
    void storedValuesHaveStableFormats() {
        // 16-byte salt -> 32 hex chars; SHA-256 digest -> 64 hex chars.
        PasswordHasher.HashedPassword hashed = hasher.hash("123456");

        assertEquals(32, hashed.saltHex().length());
        assertEquals(64, hashed.hashHex().length());
    }
}