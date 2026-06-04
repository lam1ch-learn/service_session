package ru.promo.otp;

import org.junit.jupiter.api.Test;
import ru.promo.otp.service.PasswordService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordServiceTest {
    private final PasswordService passwordService = new PasswordService();

    @Test
    void hashesPasswordAndChecksItBack() {
        String hash = passwordService.hash("good-password");

        assertTrue(passwordService.matches("good-password", hash));
        assertFalse(passwordService.matches("bad-password", hash));
    }
}
