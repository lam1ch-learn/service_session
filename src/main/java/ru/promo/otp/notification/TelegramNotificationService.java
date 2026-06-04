package ru.promo.otp.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class TelegramNotificationService implements NotificationChannel {
    private static final Logger logger = LoggerFactory.getLogger(TelegramNotificationService.class);

    private final boolean enabled;
    private final String apiUrl;
    private final String chatId;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public TelegramNotificationService(AppConfig config) {
        this.enabled = config.getBoolean("telegram.enabled");
        this.apiUrl = config.get("telegram.api.url").formatted(config.get("telegram.bot.token"));
        this.chatId = config.get("telegram.chat.id");
    }

    @Override
    public void sendCode(String destination, String code) {
        if (!enabled) {
            logger.info("Telegram disabled. Код для {}: {}", destination, code);
            return;
        }
        String text = "%s, your confirmation code is: %s".formatted(destination, code);
        String url = "%s?chat_id=%s&text=%s".formatted(apiUrl, urlEncode(chatId), urlEncode(text));
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Telegram API вернул HTTP " + response.statusCode());
            }
            logger.info("OTP-код отправлен через Telegram для {}", destination);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Отправка в Telegram была прервана", e);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось отправить сообщение в Telegram", e);
        }
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
