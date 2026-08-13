package com.sport.server.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Утилитный класс для хеширования паролей по алгоритму SHA-256.
 */
public final class PasswordHasher {

    private PasswordHasher() {}

    public static String hash(String plain) {
        if (plain == null) throw new IllegalArgumentException("Пароль не может быть null");
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Алгоритм SHA-256 не поддерживается", e);
        }
    }

    public static boolean matches(String plain, String hash) {
        if (plain == null || hash == null) return false;
        return hash.equalsIgnoreCase(hash(plain));
    }
}
