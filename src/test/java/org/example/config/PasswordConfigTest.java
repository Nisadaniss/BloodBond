package org.example.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class PasswordConfigTest {

    @Test
    @DisplayName("Şifre özetlenir ve yalnızca doğru şifre eşleşir")
    void passwordEncoder_whenSifreOzetlenir_dogrulanir() {
        PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

        String hash = encoder.encode("Test12345!");

        assertNotEquals("Test12345!", hash);
        assertTrue(encoder.matches("Test12345!", hash));
        assertFalse(encoder.matches("Yanlis123!", hash));
    }
}
