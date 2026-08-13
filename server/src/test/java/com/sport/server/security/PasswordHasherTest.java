package com.sport.server.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для класса PasswordHasher (SHA-256).
 */
class PasswordHasherTest {

    @Test
    void hash_shouldReturnExpectedSha256ForPassword123() {
        // Эталонный SHA-256 для строки "password123"
        String expected = "ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f";
        assertEquals(expected, PasswordHasher.hash("password123"));
    }

    @Test
    void hash_shouldReturn64HexChars() {
        String h = PasswordHasher.hash("любой_пароль_12345");
        assertNotNull(h);
        assertEquals(64, h.length());
        assertTrue(h.matches("[0-9a-f]{64}"), "Хеш должен состоять из 64 hex символов");
    }

    @Test
    void hash_shouldBeDeterministic() {
        assertEquals(PasswordHasher.hash("test"), PasswordHasher.hash("test"));
    }

    @Test
    void hash_shouldDifferForDifferentInputs() {
        assertNotEquals(PasswordHasher.hash("abc"), PasswordHasher.hash("abd"));
    }

    @Test
    void hash_shouldThrowOnNull() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
    }

    @Test
    void matches_shouldReturnTrueForCorrectPassword() {
        String hash = PasswordHasher.hash("MySecretPwd!");
        assertTrue(PasswordHasher.matches("MySecretPwd!", hash));
    }

    @Test
    void matches_shouldReturnFalseForWrongPassword() {
        String hash = PasswordHasher.hash("MySecretPwd!");
        assertFalse(PasswordHasher.matches("WrongPwd", hash));
    }

    @Test
    void matches_shouldReturnFalseForNulls() {
        assertFalse(PasswordHasher.matches(null, "abc"));
        assertFalse(PasswordHasher.matches("abc", null));
    }
}
