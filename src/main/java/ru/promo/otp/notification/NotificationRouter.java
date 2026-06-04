package ru.promo.otp.notification;

import ru.promo.otp.model.OtpChannel;

import java.util.EnumMap;
import java.util.Map;

public class NotificationRouter {
    private final Map<OtpChannel, NotificationChannel> channels = new EnumMap<>(OtpChannel.class);

    public void register(OtpChannel channel, NotificationChannel sender) {
        channels.put(channel, sender);
    }

    public void send(OtpChannel channel, String destination, String code) {
        NotificationChannel sender = channels.get(channel);
        if (sender == null) {
            throw new IllegalArgumentException("Канал отправки не настроен: " + channel);
        }
        sender.sendCode(destination, code);
    }
}
