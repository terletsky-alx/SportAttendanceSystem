package com.sport.server.dao;

import com.sport.common.model.Session;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SessionDao implements IDao<Session> {

    private static final Logger log = LoggerFactory.getLogger(SessionDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT s.session_id, s.schedule_id, s.group_id, g.group_name, s.trainer_id, " +
            "u.full_name AS trainer_name, s.session_date, s.start_time, s.duration_minutes, " +
            "s.notes, s.created_at FROM sessions s " +
            "LEFT JOIN sport_groups g ON g.group_id = s.group_id " +
            "LEFT JOIN users u ON u.user_id = s.trainer_id ";

    @Override
    public Session findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE s.session_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById session", e);
        }
        return null;
    }

    @Override
    public List<Session> findAll() {
        List<Session> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     SELECT_BASE + "ORDER BY s.session_date DESC, s.start_time DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll sessions", e);
        }
        return result;
    }

    public List<Session> findByGroup(int groupId) {
        List<Session> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE s.group_id = ? ORDER BY s.session_date DESC, s.start_time DESC")) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByGroup session", e);
        }
        return result;
    }

    public List<Session> findByTrainerBetween(int trainerId, java.time.LocalDate from, java.time.LocalDate to) {
        List<Session> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE s.trainer_id = ? AND s.session_date BETWEEN ? AND ? " +
                     "ORDER BY s.session_date DESC")) {
            ps.setInt(1, trainerId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByTrainerBetween", e);
        }
        return result;
    }

    @Override
    public boolean save(Session s) {
        if (s.getSessionId() > 0) return false; // обновление сессий не реализуем
        String sql = "INSERT INTO sessions (schedule_id, group_id, trainer_id, session_date, " +
                "start_time, duration_minutes, notes) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING session_id";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (s.getScheduleId() != null) ps.setInt(1, s.getScheduleId());
            else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, s.getGroupId());
            ps.setInt(3, s.getTrainerId());
            ps.setDate(4, Date.valueOf(s.getSessionDate()));
            ps.setTime(5, Time.valueOf(s.getStartTime()));
            ps.setInt(6, s.getDurationMinutes());
            ps.setString(7, s.getNotes());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    s.setSessionId(rs.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка insert session", e);
        }
        return false;
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM sessions WHERE session_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete session", e);
            return false;
        }
    }

    private Session map(ResultSet rs) throws SQLException {
        Session s = new Session();
        s.setSessionId(rs.getInt("session_id"));
        int sid = rs.getInt("schedule_id");
        if (!rs.wasNull()) s.setScheduleId(sid);
        s.setGroupId(rs.getInt("group_id"));
        s.setGroupName(rs.getString("group_name"));
        s.setTrainerId(rs.getInt("trainer_id"));
        s.setTrainerName(rs.getString("trainer_name"));
        Date d = rs.getDate("session_date");
        if (d != null) s.setSessionDate(d.toLocalDate());
        Time t = rs.getTime("start_time");
        if (t != null) s.setStartTime(t.toLocalTime());
        s.setDurationMinutes(rs.getInt("duration_minutes"));
        s.setNotes(rs.getString("notes"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) s.setCreatedAt(ts.toLocalDateTime());
        return s;
    }
}
