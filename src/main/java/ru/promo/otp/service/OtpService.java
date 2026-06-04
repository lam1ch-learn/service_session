package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.dao.OtpCodeDao;
import ru.promo.otp.dao.OtpConfigDao;
import ru.promo.otp.model.OtpChannel;
import ru.promo.otp.model.OtpCode;
import ru.promo.otp.model.OtpConfig;
import ru.promo.otp.notification.NotificationRouter;

import java.security.SecureRandom;
import java.time.LocalDateTime;

public class OtpService {
    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpConfigDao configDao;
    private final OtpCodeDao otpCodeDao;
    private final NotificationRouter notificationRouter;

    public OtpService(OtpConfigDao configDao, OtpCodeDao otpCodeDao, NotificationRouter notificationRouter) {
        this.configDao = configDao;
        this.otpCodeDao = otpCodeDao;
        this.notificationRouter = notificationRouter;
    }

    public OtpCode generate(long userId, String operationId, OtpChannel channel, String destination) {
        if (operationId == null || operationId.isBlank()) {
            throw new IllegalArgumentException("operationId обязателен");
        }
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("destination обязателен");
        }
        OtpConfig config = configDao.get();
        String code = randomDigits(config.codeLength());
        OtpCode otp = otpCodeDao.create(userId, operationId.trim(), code, LocalDateTime.now().plusMinutes(config.ttlMinutes()));
        notificationRouter.send(channel, destination, code);
        logger.info("OTP создан: userId={}, operationId={}, channel={}, expiresAt={}",
                userId, operationId, channel, otp.expiresAt());
        return otp;
    }

    public boolean validate(long userId, String operationId, String code) {
        OtpCode otp = otpCodeDao.findActive(userId, operationId, code)
                .orElseThrow(() -> new IllegalArgumentException("Активный OTP-код не найден"));
        if (otp.expiresAt().isBefore(LocalDateTime.now())) {
            // Плановый воркер тоже это подберет, но на запросе лучше не ждать следующего тика.
            otpCodeDao.expireOldCodes();
            return false;
        }
        otpCodeDao.markUsed(otp.id());
        logger.info("OTP использован: userId={}, operationId={}", userId, operationId);
        return true;
    }

    public int expireOldCodes() {
        return otpCodeDao.expireOldCodes();
    }

    private String randomDigits(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(RANDOM.nextInt(10));
        }
        return builder.toString();
    }
}
