package ru.promo.otp.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

public class HealthHandler implements HttpHandler {
    private final HttpSupport http;

    public HealthHandler(HttpSupport http) {
        this.http = http;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        http.sendText(exchange, 200, "OTP service is alive");
    }
}
