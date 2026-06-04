package ru.promo.otp.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.model.OtpChannel;
import ru.promo.otp.model.OtpCode;
import ru.promo.otp.model.Role;
import ru.promo.otp.service.OtpService;
import ru.promo.otp.service.TokenService;

import java.io.IOException;
import java.util.Map;

public class UserOtpHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(UserOtpHandler.class);

    private final HttpSupport http;
    private final OtpService otpService;

    public UserOtpHandler(HttpSupport http, OtpService otpService) {
        this.http = http;
        this.otpService = otpService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            logger.info("{} {}", exchange.getRequestMethod(), exchange.getRequestURI());
            TokenService.TokenPrincipal principal = http.requireRole(exchange, Role.USER);
            String path = exchange.getRequestURI().getPath();

            if ("POST".equals(exchange.getRequestMethod()) && "/api/user/otp".equals(path)) {
                GenerateRequest request = http.readJson(exchange, GenerateRequest.class);
                OtpCode otp = otpService.generate(principal.userId(), request.operationId(), request.channel(), request.destination());
                http.sendJson(exchange, 201, Map.of(
                        "otpId", otp.id(),
                        "operationId", otp.operationId(),
                        "status", otp.status(),
                        "expiresAt", otp.expiresAt()
                ));
                return;
            }
            if ("POST".equals(exchange.getRequestMethod()) && "/api/user/otp/validate".equals(path)) {
                ValidateRequest request = http.readJson(exchange, ValidateRequest.class);
                boolean valid = otpService.validate(principal.userId(), request.operationId(), request.code());
                http.sendJson(exchange, 200, Map.of("valid", valid));
                return;
            }
            http.sendJson(exchange, 404, Map.of("error", "Маршрут не найден"));
        } catch (Exception e) {
            logger.error("Ошибка user OTP API", e);
            http.handleError(exchange, e);
        }
    }

    public record GenerateRequest(String operationId, OtpChannel channel, String destination) {
    }

    public record ValidateRequest(String operationId, String code) {
    }
}
