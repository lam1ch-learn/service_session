package ru.promo.otp.service;

import ru.promo.otp.dao.OtpConfigDao;
import ru.promo.otp.dao.UserDao;
import ru.promo.otp.model.OtpConfig;
import ru.promo.otp.model.User;

import java.util.List;

public class AdminService {
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;

    public AdminService(UserDao userDao, OtpConfigDao otpConfigDao) {
        this.userDao = userDao;
        this.otpConfigDao = otpConfigDao;
    }

    public OtpConfig getOtpConfig() {
        return otpConfigDao.get();
    }

    public OtpConfig updateOtpConfig(int codeLength, int ttlMinutes) {
        if (codeLength < 4 || codeLength > 10) {
            throw new IllegalArgumentException("Длина OTP-кода должна быть от 4 до 10 цифр");
        }
        if (ttlMinutes < 1 || ttlMinutes > 1440) {
            throw new IllegalArgumentException("Время жизни OTP должно быть от 1 до 1440 минут");
        }
        return otpConfigDao.update(codeLength, ttlMinutes);
    }

    public List<User> users() {
        return userDao.findRegularUsers();
    }

    public void deleteUser(long id) {
        if (!userDao.deleteRegularUser(id)) {
            throw new IllegalArgumentException("Обычный пользователь с таким id не найден");
        }
    }
}
