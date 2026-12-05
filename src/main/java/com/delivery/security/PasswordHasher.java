package com.delivery.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Password hashing with a per-user random salt (SHA-256 + salt).
 *
 * <h2>Why a salt?</h2>
 * A plain SHA-256 of a password is trivially reversible via precomputed rainbow
 * tables and lets identical passwords across users share the same hash — an attacker
 * who dumps the database instantly learns that two accounts use the same password.
 * Prepending a unique random <b>salt</b> (16 bytes from {@link SecureRandom}) before
 * hashing defeats both attacks: every row gets a distinct digest, and rainbow tables
 * become useless because they would have to be rebuilt per salt.
 *
 * <h2>Why not bcrypt/argon2?</h2>
 * This is an educational project demonstrating architecture principles; the goal here
 * is "no plain-text passwords in the DB + salt", not production-grade key stretching.
 * A real system would use a slow, memory-hard KDF (bcrypt, argon2). The design keeps
 * hashing isolated behind this single class so that swapping the algorithm touches
 * only one file.
 *
 * <h2>Constant-time comparison</h2>
 * {@link #matches(String, String, String)} compares digests with
 * {@link MessageDigest#isEqual(byte[], byte[])}, which does not short-circuit on the
 * first differing byte — this avoids leaking hash content through response timing.
 */
public class PasswordHasher {

    /** Size of the random salt in bytes (128 bits). */
    private static final int SALT_BYTES = 16;

    private final SecureRandom random = new SecureRandom();

    /**
     * Immutable result of hashing: both parts must be persisted together, so they
     * travel as one value instead of two loosely coupled strings.
     *
     * @param saltHex hex-encoded salt (stored in {@code users.password_salt})
     * @param hashHex hex-encoded SHA-256(salt + password) digest
     */
    public record HashedPassword(String saltHex, String hashHex) { }

    /** Generates a fresh random salt and hashes the given plain password with it. */
    public HashedPassword hash(String plainPassword) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return new HashedPassword(toHex(salt), digest(salt, plainPassword));
    }

    /**
     * Verifies a plain password against the stored salt and hash.
     *
     * <p>The comparison is constant-time: an attacker cannot learn how many leading
     * bytes of the digest matched by measuring response time.</p>
     */
    public boolean matches(String plainPassword, String saltHex, String expectedHashHex) {
        if (plainPassword == null || saltHex == null || expectedHashHex == null) {
            return false;
        }
        byte[] actual = fromHex(digest(fromHex(saltHex), plainPassword));
        byte[] expected = fromHex(expectedHashHex);
        return MessageDigest.isEqual(actual, expected);
    }

    /** SHA-256 over (salt bytes || password UTF-8 bytes). */
    private String digest(byte[] salt, String plainPassword) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            sha.update(plainPassword.getBytes(StandardCharsets.UTF_8));
            return toHex(sha.digest());
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandated by the JLS for every Java platform since 1.4.
            throw new IllegalStateException("SHA-256 is not available on this JVM", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private static byte[] fromHex(String hex) {
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Hex string must have even length");
        }
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }
}