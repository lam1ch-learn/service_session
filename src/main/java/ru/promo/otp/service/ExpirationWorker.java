package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExpirationWorker {
    private static final Logger logger = LoggerFactory.getLogger(ExpirationWorker.class);

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final OtpService otpService;
    private final long intervalSeconds;

    public ExpirationWorker(OtpService otpService, long intervalSeconds) {
        this.otpService = otpService;
        this.intervalSeconds = intervalSeconds;
    }

    public void start() {
        executor.scheduleAtFixedRate(() -> {
            try {
                int expired = otpService.expireOldCodes();
                if (expired > 0) {
                    logger.info("Просрочено OTP-кодов: {}", expired);
                }
            } catch (Exception e) {
                logger.error("Воркер просрочки OTP упал на текущем проходе", e);
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }
}
