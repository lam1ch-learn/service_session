package ru.promo.otp.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.model.Role;
import ru.promo.otp.service.TokenService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class HttpSupport {
    private static final Logger logger = LoggerFactory.getLogger(HttpSupport.class);

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final TokenService tokenService;

    public HttpSupport(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    public <T> T readJson(HttpExchange exchange, Class<T> type) throws IOException {
        return objectMapper.readValue(exchange.getRequestBody(), type);
    }

    public void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = objectMapper.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        logger.info("Response {} {} -> {}", exchange.getRequestMethod(), exchange.getRequestURI(), status);
        exchange.close();
    }

    public void sendText(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        logger.info("Response {} {} -> {}", exchange.getRequestMethod(), exchange.getRequestURI(), status);
        exchange.close();
    }

    public TokenService.TokenPrincipal requireRole(HttpExchange exchange, Role role) {
        TokenService.TokenPrincipal principal = requireAuth(exchange);
        if (principal.role() != role) {
            throw new SecurityException("Недостаточно прав для этого API");
        }
        return principal;
    }

    public TokenService.TokenPrincipal requireAuth(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new SecurityException("Нужен Authorization: Bearer <token>");
        }
        return tokenService.verify(header.substring("Bearer ".length()))
                .orElseThrow(() -> new SecurityException("Токен невалиден или истек"));
    }

    public void handleError(HttpExchange exchange, Exception e) throws IOException {
        if (e instanceof SecurityException) {
            sendJson(exchange, 403, Map.of("error", e.getMessage()));
        } else if (e instanceof IllegalArgumentException) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } else {
            sendJson(exchange, 500, Map.of("error", "Внутренняя ошибка сервиса"));
        }
    }
}
