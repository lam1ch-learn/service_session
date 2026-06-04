package ru.promo.otp.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public class FileNotificationService implements NotificationChannel {
    private static final Logger logger = LoggerFactory.getLogger(FileNotificationService.class);

    private final Path path;

    public FileNotificationService(AppConfig config) {
        this.path = Path.of(config.get("file.codes.path"));
    }

    @Override
    public void sendCode(String destination, String code) {
        String line = "%s | destination=%s | code=%s%n".formatted(LocalDateTime.now(), destination, code);
        try {
            Files.writeString(path, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            logger.info("OTP-код сохранен в файл {}", path.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сохранить OTP-код в файл", e);
        }
    }
}
