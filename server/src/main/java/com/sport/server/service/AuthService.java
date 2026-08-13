package com.sport.server.service;

import com.sport.common.model.User;
import com.sport.common.model.UserRole;
import com.sport.server.dao.UserDao;
import com.sport.server.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Сервис аутентификации и регистрации.
 */
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final UserDao userDao;

    public AuthService() {
        this.userDao = new UserDao();
    }

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * Проверка учётных данных. При успехе возвращает User (без password_hash).
     * При неудаче бросает AuthException.
     */
    public User login(String username, String password) throws AuthException {
        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            throw new AuthException("Логин и пароль обязательны");
        }
        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            log.warn("Попытка входа с несуществующим логином: {}", username);
            throw new AuthException("Неверный логин или пароль");
        }
        if (!user.isActive()) {
            throw new AuthException("Учётная запись заблокирована");
        }
        String storedHash = userDao.getPasswordHash(user.getUserId());
        if (!PasswordHasher.matches(password, storedHash)) {
            log.warn("Неверный пароль для пользователя {}", username);
            throw new AuthException("Неверный логин или пароль");
        }
        log.info("Успешный вход: {} (роль: {})", username, user.getRole());
        return user;
    }

    /**
     * Регистрация нового пользователя.
     */
    public User register(String username, String password, String fullName,
                         String email, String phone, java.time.LocalDate birthDate,
                         UserRole role) throws AuthException {
        validateRegistration(username, password, fullName, email, role);

        if (userDao.existsByUsername(username.trim())) {
            throw new AuthException("Логин уже занят");
        }
        if (userDao.existsByEmail(email.trim())) {
            throw new AuthException("Пользователь с таким email уже существует");
        }

        User u = new User();
        u.setUsername(username.trim());
        u.setPasswordHash(PasswordHasher.hash(password));
        u.setFullName(fullName.trim());
        u.setEmail(email.trim());
        u.setPhone(phone);
        u.setBirthDate(birthDate);
        u.setRole(role);
        u.setActive(true);

        if (!userDao.save(u)) {
            throw new AuthException("Не удалось сохранить пользователя");
        }
        log.info("Зарегистрирован пользователь {} (роль: {})", username, role);
        return u;
    }

    public void changePassword(int userId, String currentPassword, String newPassword) throws AuthException {
        if (newPassword == null || newPassword.length() < 6) {
            throw new AuthException("Пароль должен быть не менее 6 символов");
        }
        String stored = userDao.getPasswordHash(userId);
        if (!PasswordHasher.matches(currentPassword, stored)) {
            throw new AuthException("Неверный текущий пароль");
        }
        if (!userDao.updatePassword(userId, PasswordHasher.hash(newPassword))) {
            throw new AuthException("Не удалось обновить пароль");
        }
    }

    private void validateRegistration(String username, String password, String fullName,
                                      String email, UserRole role) throws AuthException {
        if (username == null || username.trim().length() < 3)
            throw new AuthException("Логин должен быть не менее 3 символов");
        if (password == null || password.length() < 6)
            throw new AuthException("Пароль должен быть не менее 6 символов");
        if (fullName == null || fullName.isBlank())
            throw new AuthException("Полное имя обязательно");
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new AuthException("Некорректный email");
        if (role == null)
            throw new AuthException("Роль обязательна");
    }

    public static class AuthException extends Exception {
        public AuthException(String msg) { super(msg); }
    }
}
