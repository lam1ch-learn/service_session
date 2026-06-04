package ru.promo.otp.db;

import ru.promo.otp.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    private final AppConfig config;

    public Database(AppConfig config) {
        this.config = config;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config.get("db.url"),
                config.get("db.user"),
                config.get("db.password")
        );
    }
}
