package data_access;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordHasherTest {

    @Test
    void testCorrectPassword() {
        String hash = PasswordHasher.hash("test123");

        assertTrue(
                PasswordHasher.matches("test123", hash)
        );
    }

    @Test
    void testIncorrectPassword() {
        String hash = PasswordHasher.hash("test123");

        assertFalse(
                PasswordHasher.matches("wrong123", hash)
        );
    }

    @Test
    void testPasswordIsNotPlainText() {
        String hash = PasswordHasher.hash("test123");

        assertNotEquals("test123", hash);
    }

    @Test
    void testDifferentSalts() {
        String hash1 = PasswordHasher.hash("test123");
        String hash2 = PasswordHasher.hash("test123");

        assertNotEquals(hash1, hash2);

        assertTrue(PasswordHasher.matches("test123", hash1));
        assertTrue(PasswordHasher.matches("test123", hash2));
    }
}