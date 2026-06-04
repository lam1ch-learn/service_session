package ru.promo.otp.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;
import ru.promo.otp.service.AuthService;

import java.io.IOException;
import java.util.Map;

public class AuthHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(AuthHandler.class);

    private final HttpSupport http;
    private final AuthService authService;

    public AuthHandler(HttpSupport http, AuthService authService) {
        this.http = http;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            logger.info("{} {}", exchange.getRequestMethod(), exchange.getRequestURI());
            if ("POST".equals(exchange.getRequestMethod()) && "/api/auth/register".equals(exchange.getRequestURI().getPath())) {
                RegisterRequest request = http.readJson(exchange, RegisterRequest.class);
                User user = authService.register(request.login(), request.password(), request.role() == null ? Role.USER : request.role());
                http.sendJson(exchange, 201, Map.of("id", user.id(), "login", user.login(), "role", user.role()));
                return;
            }
            if ("POST".equals(exchange.getRequestMethod()) && "/api/auth/login".equals(exchange.getRequestURI().getPath())) {
                LoginRequest request = http.readJson(exchange, LoginRequest.class);
                String token = authService.login(request.login(), request.password());
                http.sendJson(exchange, 200, Map.of("token", token, "tokenType", "Bearer"));
                return;
            }
            http.sendJson(exchange, 404, Map.of("error", "Маршрут не найден"));
        } catch (Exception e) {
            logger.error("Ошибка auth API", e);
            http.handleError(exchange, e);
        }
    }

    public record RegisterRequest(String login, String password, Role role) {
    }

    public record LoginRequest(String login, String password) {
    }
}
