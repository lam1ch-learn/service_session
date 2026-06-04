package ru.promo.otp.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.model.OtpConfig;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;
import ru.promo.otp.service.AdminService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class AdminHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(AdminHandler.class);

    private final HttpSupport http;
    private final AdminService adminService;

    public AdminHandler(HttpSupport http, AdminService adminService) {
        this.http = http;
        this.adminService = adminService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            logger.info("{} {}", exchange.getRequestMethod(), exchange.getRequestURI());
            http.requireRole(exchange, Role.ADMIN);
            String path = exchange.getRequestURI().getPath();

            if ("GET".equals(exchange.getRequestMethod()) && "/api/admin/otp-config".equals(path)) {
                http.sendJson(exchange, 200, adminService.getOtpConfig());
                return;
            }
            if ("PUT".equals(exchange.getRequestMethod()) && "/api/admin/otp-config".equals(path)) {
                ConfigRequest request = http.readJson(exchange, ConfigRequest.class);
                OtpConfig config = adminService.updateOtpConfig(request.codeLength(), request.ttlMinutes());
                http.sendJson(exchange, 200, config);
                return;
            }
            if ("GET".equals(exchange.getRequestMethod()) && "/api/admin/users".equals(path)) {
                List<Map<String, Object>> users = adminService.users().stream()
                        .map(this::publicUser)
                        .toList();
                http.sendJson(exchange, 200, users);
                return;
            }
            if ("DELETE".equals(exchange.getRequestMethod()) && path.startsWith("/api/admin/users/")) {
                long id = Long.parseLong(path.substring("/api/admin/users/".length()));
                adminService.deleteUser(id);
                http.sendJson(exchange, 200, Map.of("deleted", true));
                return;
            }
            http.sendJson(exchange, 404, Map.of("error", "Маршрут не найден"));
        } catch (Exception e) {
            logger.error("Ошибка admin API", e);
            http.handleError(exchange, e);
        }
    }

    private Map<String, Object> publicUser(User user) {
        return Map.of("id", user.id(), "login", user.login(), "role", user.role(), "createdAt", user.createdAt());
    }

    public record ConfigRequest(int codeLength, int ttlMinutes) {
    }
}
