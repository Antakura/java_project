package com.delivery.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class PasswordHasher {

    private static final int SALT_BYTES = 16;

    private final SecureRandom random = new SecureRandom();

    public record HashedPassword(String saltHex, String hashHex) { }

    public HashedPassword hash(String plainPassword) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return new HashedPassword(toHex(salt), digest(salt, plainPassword));
    }

    public boolean matches(String plainPassword, String saltHex, String expectedHashHex) {
        if (plainPassword == null || saltHex == null || expectedHashHex == null) {
            return false;
        }
        byte[] actual = fromHex(digest(fromHex(saltHex), plainPassword));
        byte[] expected = fromHex(expectedHashHex);
        return MessageDigest.isEqual(actual, expected);
    }

    private String digest(byte[] salt, String plainPassword) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            sha.update(plainPassword.getBytes(StandardCharsets.UTF_8));
            return toHex(sha.digest());
        } catch (NoSuchAlgorithmException e) {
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
