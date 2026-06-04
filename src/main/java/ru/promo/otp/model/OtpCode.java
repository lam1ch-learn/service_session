package ru.promo.otp.model;

import java.time.LocalDateTime;

public record OtpCode(
        long id,
        long userId,
        String operationId,
        String code,
        OtpStatus status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        LocalDateTime usedAt
) {
}
