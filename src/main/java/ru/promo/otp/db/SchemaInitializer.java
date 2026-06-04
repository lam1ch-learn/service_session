package ru.promo.otp.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class SchemaInitializer {
    private static final Logger logger = LoggerFactory.getLogger(SchemaInitializer.class);

    private final Database database;
    private final AppConfig config;

    public SchemaInitializer(Database database, AppConfig config) {
        this.database = database;
        this.config = config;
    }

    public void init() {
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGSERIAL PRIMARY KEY,
                        login VARCHAR(100) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL,
                        role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'USER')),
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS otp_config (
                        id SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
                        code_length INT NOT NULL CHECK (code_length BETWEEN 4 AND 10),
                        ttl_minutes INT NOT NULL CHECK (ttl_minutes BETWEEN 1 AND 1440),
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS otp_codes (
                        id BIGSERIAL PRIMARY KEY,
                        user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        operation_id VARCHAR(120) NOT NULL,
                        code VARCHAR(20) NOT NULL,
                        status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED')),
                        expires_at TIMESTAMP NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        used_at TIMESTAMP NULL
                    )
                    """);
            statement.execute("""
                    INSERT INTO otp_config (id, code_length, ttl_minutes)
                    VALUES (1, %d, %d)
                    ON CONFLICT (id) DO NOTHING
                    """.formatted(config.getInt("otp.default.length"), config.getInt("otp.default.ttl.minutes")));
            logger.info("Схема БД готова к работе");
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось подготовить схему PostgreSQL", e);
        }
    }
}
