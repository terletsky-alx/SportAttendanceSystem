package com.sport.server.dao;

import com.sport.common.model.User;
import com.sport.common.model.UserRole;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с пользователями.
 */
public class UserDao implements IDao<User> {

    private static final Logger log = LoggerFactory.getLogger(UserDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT user_id, username, password_hash, full_name, email, phone, " +
            "birth_date, role, created_at, is_active FROM users ";

    @Override
    public User findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE user_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById", e);
        }
        return null;
    }

    @Override
    public List<User> findAll() {
        List<User> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     SELECT_BASE + "ORDER BY role, full_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll", e);
        }
        return result;
    }

    public List<User> findByRole(UserRole role) {
        List<User> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     SELECT_BASE + "WHERE role = ?::user_role AND is_active ORDER BY full_name")) {
            ps.setString(1, role.getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByRole", e);
        }
        return result;
    }

    public User findByUsername(String username) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findByUsername", e);
        }
        return null;
    }

    public boolean existsByUsername(String username) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Ошибка existsByUsername", e);
            return false;
        }
    }

    public boolean existsByEmail(String email) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM users WHERE email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Ошибка existsByEmail", e);
            return false;
        }
    }

    @Override
    public boolean save(User u) {
        if (u.getUserId() > 0) {
            return update(u);
        }
        return insert(u);
    }

    private boolean insert(User u) {
        String sql = "INSERT INTO users (username, password_hash, full_name, email, phone, " +
                "birth_date, role) VALUES (?, ?, ?, ?, ?, ?, ?::user_role) RETURNING user_id";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getEmail());
            ps.setString(5, u.getPhone());
            ps.setDate(6, u.getBirthDate() == null ? null : Date.valueOf(u.getBirthDate()));
            ps.setString(7, u.getRole().getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    u.setUserId(rs.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка insert user", e);
        }
        return false;
    }

    private boolean update(User u) {
        String sql = "UPDATE users SET full_name=?, email=?, phone=?, birth_date=?, " +
                "role=?::user_role, is_active=? WHERE user_id=?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPhone());
            ps.setDate(4, u.getBirthDate() == null ? null : Date.valueOf(u.getBirthDate()));
            ps.setString(5, u.getRole().getDbValue());
            ps.setBoolean(6, u.isActive());
            ps.setInt(7, u.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка update user", e);
        }
        return false;
    }

    public boolean updatePassword(int userId, String newHash) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE users SET password_hash=? WHERE user_id=?")) {
            ps.setString(1, newHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка updatePassword", e);
            return false;
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete user", e);
            return false;
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        // password_hash на клиент не возвращаем
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        Date bd = rs.getDate("birth_date");
        u.setBirthDate(bd == null ? null : bd.toLocalDate());
        u.setRole(UserRole.fromDb(rs.getString("role")));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) u.setCreatedAt(ts.toLocalDateTime());
        u.setActive(rs.getBoolean("is_active"));
        return u;
    }

    /** Только для нужд аутентификации — возвращает хеш */
    public String getPasswordHash(int userId) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT password_hash FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }
        } catch (SQLException e) {
            log.error("Ошибка getPasswordHash", e);
        }
        return null;
    }
}
