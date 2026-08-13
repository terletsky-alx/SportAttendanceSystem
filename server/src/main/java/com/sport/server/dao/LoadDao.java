package com.sport.server.dao;

import com.sport.common.model.Load;
import com.sport.common.model.LoadIntensity;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoadDao implements IDao<Load> {

    private static final Logger log = LoggerFactory.getLogger(LoadDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT l.load_id, l.session_id, l.user_id, u.full_name AS user_full_name, " +
            "l.duration_minutes, l.intensity, l.load_value, l.notes " +
            "FROM loads l LEFT JOIN users u ON u.user_id = l.user_id ";

    @Override
    public Load findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE l.load_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById load", e);
        }
        return null;
    }

    @Override
    public List<Load> findAll() {
        List<Load> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll loads", e);
        }
        return result;
    }

    public List<Load> findByUser(int userId, LocalDate from, LocalDate to) {
        List<Load> result = new ArrayList<>();
        String sql = SELECT_BASE +
                "JOIN sessions s ON s.session_id = l.session_id " +
                "WHERE l.user_id = ? AND s.session_date BETWEEN ? AND ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByUser loads", e);
        }
        return result;
    }

    public List<Load> findBySession(int sessionId) {
        List<Load> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE l.session_id = ?")) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findBySession loads", e);
        }
        return result;
    }

    public boolean deleteBySession(int sessionId) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM loads WHERE session_id = ?")) {
            ps.setInt(1, sessionId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            log.error("Ошибка deleteBySession loads", e);
            return false;
        }
    }

    public boolean saveBatchInTx(Connection c, List<Load> list) throws SQLException {
        String sql = "INSERT INTO loads (session_id, user_id, duration_minutes, intensity, load_value) " +
                "VALUES (?, ?, ?, ?::load_intensity, ?) " +
                "ON CONFLICT (session_id, user_id) DO UPDATE SET " +
                "duration_minutes = EXCLUDED.duration_minutes, " +
                "intensity = EXCLUDED.intensity, load_value = EXCLUDED.load_value";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Load l : list) {
                ps.setInt(1, l.getSessionId());
                ps.setInt(2, l.getUserId());
                ps.setInt(3, l.getDurationMinutes());
                ps.setString(4, l.getIntensity().getDbValue());
                ps.setBigDecimal(5, l.getLoadValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return true;
    }

    @Override
    public boolean save(Load l) {
        try (Connection c = db.getConnection()) {
            return saveBatchInTx(c, List.of(l));
        } catch (SQLException e) {
            log.error("Ошибка save load", e);
            return false;
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM loads WHERE load_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete load", e);
            return false;
        }
    }

    /** Сумма часов нагрузки пользователя за период (в минутах load_value, переведём в часы). */
    public double getTotalHoursByUser(int userId, LocalDate from, LocalDate to) {
        String sql = "SELECT COALESCE(SUM(l.load_value), 0) AS total " +
                "FROM loads l JOIN sessions s ON s.session_id = l.session_id " +
                "WHERE l.user_id = ? AND s.session_date BETWEEN ? AND ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("total") / 60.0;
            }
        } catch (SQLException e) {
            log.error("Ошибка getTotalHoursByUser", e);
        }
        return 0.0;
    }

    /** Сумма часов нагрузки тренера за период (по всем его занятиям). */
    public double getTrainerHours(int trainerId, LocalDate from, LocalDate to) {
        String sql = "SELECT COALESCE(SUM(s.duration_minutes), 0) AS total " +
                "FROM sessions s WHERE s.trainer_id = ? AND s.session_date BETWEEN ? AND ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("total") / 60.0;
            }
        } catch (SQLException e) {
            log.error("Ошибка getTrainerHours", e);
        }
        return 0.0;
    }

    private Load map(ResultSet rs) throws SQLException {
        Load l = new Load();
        l.setLoadId(rs.getInt("load_id"));
        l.setSessionId(rs.getInt("session_id"));
        l.setUserId(rs.getInt("user_id"));
        l.setUserFullName(rs.getString("user_full_name"));
        l.setDurationMinutes(rs.getInt("duration_minutes"));
        l.setIntensity(LoadIntensity.fromDb(rs.getString("intensity")));
        l.setLoadValue(rs.getBigDecimal("load_value"));
        l.setNotes(rs.getString("notes"));
        return l;
    }
}
