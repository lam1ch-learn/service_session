package ru.promo.otp;

import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;
import ru.promo.otp.dao.OtpCodeDao;
import ru.promo.otp.dao.OtpConfigDao;
import ru.promo.otp.dao.UserDao;
import ru.promo.otp.db.Database;
import ru.promo.otp.db.SchemaInitializer;
import ru.promo.otp.http.AdminHandler;
import ru.promo.otp.http.AuthHandler;
import ru.promo.otp.http.HealthHandler;
import ru.promo.otp.http.HttpSupport;
import ru.promo.otp.http.UserOtpHandler;
import ru.promo.otp.model.OtpChannel;
import ru.promo.otp.notification.EmailNotificationService;
import ru.promo.otp.notification.FileNotificationService;
import ru.promo.otp.notification.NotificationRouter;
import ru.promo.otp.notification.SmsNotificationService;
import ru.promo.otp.notification.TelegramNotificationService;
import ru.promo.otp.service.AdminService;
import ru.promo.otp.service.AuthService;
import ru.promo.otp.service.ExpirationWorker;
import ru.promo.otp.service.OtpService;
import ru.promo.otp.service.PasswordService;
import ru.promo.otp.service.TokenService;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class App {
    private static final Logger logger = LoggerFactory.getLogger(App.class);

    public static void main(String[] args) throws Exception {
        AppConfig config = new AppConfig();
        Database database = new Database(config);
        new SchemaInitializer(database, config).init();

        UserDao userDao = new UserDao(database);
        OtpConfigDao otpConfigDao = new OtpConfigDao(database);
        OtpCodeDao otpCodeDao = new OtpCodeDao(database);

        TokenService tokenService = new TokenService(config);
        PasswordService passwordService = new PasswordService();
        AuthService authService = new AuthService(userDao, passwordService, tokenService);
        AdminService adminService = new AdminService(userDao, otpConfigDao);

        NotificationRouter notificationRouter = new NotificationRouter();
        notificationRouter.register(OtpChannel.EMAIL, new EmailNotificationService(config));
        notificationRouter.register(OtpChannel.SMS, new SmsNotificationService(config));
        notificationRouter.register(OtpChannel.TELEGRAM, new TelegramNotificationService(config));
        notificationRouter.register(OtpChannel.FILE, new FileNotificationService(config));

        OtpService otpService = new OtpService(otpConfigDao, otpCodeDao, notificationRouter);
        new ExpirationWorker(otpService, config.getLong("otp.expiration.check.seconds")).start();

        HttpSupport http = new HttpSupport(tokenService);
        HttpServer server = HttpServer.create(new InetSocketAddress(config.getInt("server.port")), 0);
        server.createContext("/health", new HealthHandler(http));
        server.createContext("/api/auth", new AuthHandler(http, authService));
        server.createContext("/api/admin", new AdminHandler(http, adminService));
        server.createContext("/api/user", new UserOtpHandler(http, otpService));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        logger.info("OTP service started on http://localhost:{}", config.getInt("server.port"));
    }
}
