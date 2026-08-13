package com.sport.server.dao;

import com.sport.common.model.Attendance;
import com.sport.common.model.AttendanceStatus;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDao implements IDao<Attendance> {

    private static final Logger log = LoggerFactory.getLogger(AttendanceDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT a.attendance_id, a.session_id, a.user_id, u.full_name AS user_full_name, " +
            "a.status, a.marked_at FROM attendance a " +
            "LEFT JOIN users u ON u.user_id = a.user_id ";

    @Override
    public Attendance findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE a.attendance_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById attendance", e);
        }
        return null;
    }

    @Override
    public List<Attendance> findAll() {
        List<Attendance> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll attendance", e);
        }
        return result;
    }

    public List<Attendance> findBySession(int sessionId) {
        List<Attendance> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE a.session_id = ? ORDER BY u.full_name")) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findBySession", e);
        }
        return result;
    }

    public List<Attendance> findByUser(int userId, LocalDate from, LocalDate to) {
        List<Attendance> result = new ArrayList<>();
        String sql = SELECT_BASE +
                "JOIN sessions s ON s.session_id = a.session_id " +
                "WHERE a.user_id = ? AND s.session_date BETWEEN ? AND ? " +
                "ORDER BY s.session_date DESC";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByUser attendance", e);
        }
        return result;
    }

    /** Удалить все отметки конкретного занятия. */
    public boolean deleteBySession(int sessionId) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM attendance WHERE session_id = ?")) {
            ps.setInt(1, sessionId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            log.error("Ошибка deleteBySession attendance", e);
            return false;
        }
    }

    /** Сохранить отметки в рамках уже открытой транзакции. */
    public boolean saveBatchInTx(Connection c, List<Attendance> list) throws SQLException {
        String sql = "INSERT INTO attendance (session_id, user_id, status) " +
                "VALUES (?, ?, ?::attendance_status) " +
                "ON CONFLICT (session_id, user_id) DO UPDATE SET status = EXCLUDED.status, marked_at = CURRENT_TIMESTAMP";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Attendance a : list) {
                ps.setInt(1, a.getSessionId());
                ps.setInt(2, a.getUserId());
                ps.setString(3, a.getStatus().getDbValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return true;
    }

    @Override
    public boolean save(Attendance a) {
        try (Connection c = db.getConnection()) {
            return saveBatchInTx(c, List.of(a));
        } catch (SQLException e) {
            log.error("Ошибка save attendance", e);
            return false;
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM attendance WHERE attendance_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete attendance", e);
            return false;
        }
    }

    /** Процент посещаемости группы. */
    public double getAttendanceRate(int groupId, LocalDate from, LocalDate to) {
        String sql = "SELECT " +
                "COUNT(*) FILTER (WHERE a.status = 'present') AS present_count, " +
                "COUNT(*) AS total_count " +
                "FROM attendance a " +
                "JOIN sessions s ON s.session_id = a.session_id " +
                "WHERE s.group_id = ? AND s.session_date BETWEEN ? AND ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int total = rs.getInt("total_count");
                    int present = rs.getInt("present_count");
                    return total == 0 ? 0.0 : (present * 100.0 / total);
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка getAttendanceRate", e);
        }
        return 0.0;
    }

    private Attendance map(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setAttendanceId(rs.getInt("attendance_id"));
        a.setSessionId(rs.getInt("session_id"));
        a.setUserId(rs.getInt("user_id"));
        a.setUserFullName(rs.getString("user_full_name"));
        a.setStatus(AttendanceStatus.fromDb(rs.getString("status")));
        Timestamp ts = rs.getTimestamp("marked_at");
        if (ts != null) a.setMarkedAt(ts.toLocalDateTime());
        return a;
    }
}
