package ru.promo.otp;

import org.junit.jupiter.api.Test;
import ru.promo.otp.config.AppConfig;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;
import ru.promo.otp.service.TokenService;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenServiceTest {
    @Test
    void issuesAndVerifiesSignedToken() {
        TokenService tokenService = new TokenService(new AppConfig());
        User user = new User(42, "dev", "hash", Role.USER, LocalDateTime.now());

        String token = tokenService.issue(user);
        TokenService.TokenPrincipal principal = tokenService.verify(token).orElseThrow();

        assertEquals(42, principal.userId());
        assertEquals("dev", principal.login());
        assertEquals(Role.USER, principal.role());
    }

    @Test
    void rejectsDamagedToken() {
        TokenService tokenService = new TokenService(new AppConfig());

        assertTrue(tokenService.verify("not.a.real.token").isEmpty());
    }
}
