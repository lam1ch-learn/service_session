package ru.promo.otp.dao;

import ru.promo.otp.db.Database;
import ru.promo.otp.model.OtpCode;
import ru.promo.otp.model.OtpStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {
    private final Database database;

    public OtpCodeDao(Database database) {
        this.database = database;
    }

    public OtpCode create(long userId, String operationId, String code, LocalDateTime expiresAt) {
        String sql = """
                INSERT INTO otp_codes (user_id, operation_id, code, status, expires_at)
                VALUES (?, ?, ?, 'ACTIVE', ?)
                RETURNING *
                """;
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            statement.setString(3, code);
            statement.setTimestamp(4, Timestamp.valueOf(expiresAt));
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return map(rs);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось сохранить OTP-код", e);
        }
    }

    public Optional<OtpCode> findActive(long userId, String operationId, String code) {
        String sql = """
                SELECT * FROM otp_codes
                WHERE user_id = ? AND operation_id = ? AND code = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC
                LIMIT 1
                """;
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            statement.setString(3, code);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось найти активный OTP-код", e);
        }
    }

    public void markUsed(long id) {
        updateStatus(id, OtpStatus.USED, true);
    }

    public int expireOldCodes() {
        String sql = """
                UPDATE otp_codes
                SET status = 'EXPIRED'
                WHERE status = 'ACTIVE' AND expires_at < CURRENT_TIMESTAMP
                """;
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось протухшие OTP-коды перевести в EXPIRED", e);
        }
    }

    private void updateStatus(long id, OtpStatus status, boolean setUsedAt) {
        String sql = setUsedAt
                ? "UPDATE otp_codes SET status = ?, used_at = CURRENT_TIMESTAMP WHERE id = ?"
                : "UPDATE otp_codes SET status = ? WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось обновить статус OTP-кода", e);
        }
    }

    private OtpCode map(ResultSet rs) throws SQLException {
        Timestamp usedAt = rs.getTimestamp("used_at");
        return new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                rs.getString("code"),
                OtpStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("expires_at").toLocalDateTime(),
                rs.getTimestamp("created_at").toLocalDateTime(),
                usedAt == null ? null : usedAt.toLocalDateTime()
        );
    }
}
