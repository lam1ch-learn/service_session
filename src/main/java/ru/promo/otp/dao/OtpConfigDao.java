package ru.promo.otp.dao;

import ru.promo.otp.db.Database;
import ru.promo.otp.model.OtpConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OtpConfigDao {
    private final Database database;

    public OtpConfigDao(Database database) {
        this.database = database;
    }

    public OtpConfig get() {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT code_length, ttl_minutes FROM otp_config WHERE id = 1");
             ResultSet rs = statement.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("В таблице otp_config нет обязательной записи id=1");
            }
            return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_minutes"));
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать конфигурацию OTP", e);
        }
    }

    public OtpConfig update(int codeLength, int ttlMinutes) {
        String sql = """
                UPDATE otp_config
                SET code_length = ?, ttl_minutes = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = 1
                RETURNING code_length, ttl_minutes
                """;
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, codeLength);
            statement.setInt(2, ttlMinutes);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_minutes"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось обновить конфигурацию OTP", e);
        }
    }
}
