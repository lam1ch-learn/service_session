package ru.promo.otp.notification;

public interface NotificationChannel {
    void sendCode(String destination, String code);
}
