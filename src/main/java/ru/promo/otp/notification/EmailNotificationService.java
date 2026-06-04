package ru.promo.otp.notification;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;

import java.util.Properties;

public class EmailNotificationService implements NotificationChannel {
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    private final boolean enabled;
    private final String username;
    private final String password;
    private final String fromEmail;
    private final Session session;

    public EmailNotificationService(AppConfig config) {
        this.enabled = config.getBoolean("email.enabled");
        Properties props = config.asProperties();
        this.username = config.get("email.username");
        this.password = config.get("email.password");
        this.fromEmail = config.get("email.from");
        this.session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    @Override
    public void sendCode(String destination, String code) {
        if (!enabled) {
            logger.info("Email disabled. Код для {}: {}", destination, code);
            return;
        }
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(destination));
            message.setSubject("Your OTP Code");
            message.setText("Your verification code is: " + code);
            Transport.send(message);
            logger.info("OTP-код отправлен по email на {}", destination);
        } catch (MessagingException e) {
            throw new IllegalStateException("Не удалось отправить email с OTP-кодом", e);
        }
    }
}
