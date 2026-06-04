package ru.promo.otp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.promo.otp.config.AppConfig;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class TokenService {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String secret;
    private final long ttlSeconds;

    public TokenService(AppConfig config) {
        this.secret = config.get("security.token.secret");
        this.ttlSeconds = config.getLong("security.token.ttl.minutes") * 60;
    }

    public String issue(User user) {
        long expiresAt = Instant.now().getEpochSecond() + ttlSeconds;
        String payload = encodeJson(Map.of(
                "userId", user.id(),
                "login", user.login(),
                "role", user.role().name(),
                "exp", expiresAt
        ));
        return payload + "." + sign(payload);
    }

    public Optional<TokenPrincipal> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 2 || !sign(parts[0]).equals(parts[1])) {
                return Optional.empty();
            }
            Map<?, ?> payload = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
            long exp = ((Number) payload.get("exp")).longValue();
            if (exp < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(new TokenPrincipal(
                    ((Number) payload.get("userId")).longValue(),
                    (String) payload.get("login"),
                    Role.valueOf((String) payload.get("role"))
            ));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String encodeJson(Map<String, Object> payload) {
        try {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось собрать токен", e);
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось подписать токен", e);
        }
    }

    public record TokenPrincipal(long userId, String login, Role role) {
    }
}
