package ru.promo.otp.service;

import ru.promo.otp.dao.UserDao;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;

public class AuthService {
    private final UserDao userDao;
    private final PasswordService passwordService;
    private final TokenService tokenService;

    public AuthService(UserDao userDao, PasswordService passwordService, TokenService tokenService) {
        this.userDao = userDao;
        this.passwordService = passwordService;
        this.tokenService = tokenService;
    }

    public User register(String login, String password, Role role) {
        if (login == null || login.isBlank() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Логин не должен быть пустым, пароль минимум 6 символов");
        }
        String normalizedLogin = login.trim();
        if (userDao.findByLogin(normalizedLogin).isPresent()) {
            throw new IllegalArgumentException("Пользователь с таким логином уже существует");
        }
        if (role == Role.ADMIN && userDao.adminExists()) {
            throw new IllegalArgumentException("Администратор уже существует, второго создать нельзя");
        }
        return userDao.create(normalizedLogin, passwordService.hash(password), role);
    }

    public String login(String login, String password) {
        User user = userDao.findByLogin(login)
                .orElseThrow(() -> new IllegalArgumentException("Неверный логин или пароль"));
        if (!passwordService.matches(password, user.passwordHash())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        return tokenService.issue(user);
    }
}
