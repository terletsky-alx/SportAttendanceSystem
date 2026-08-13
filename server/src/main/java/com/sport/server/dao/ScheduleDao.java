package com.sport.server.dao;

import com.sport.common.model.Schedule;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDao implements IDao<Schedule> {

    private static final Logger log = LoggerFactory.getLogger(ScheduleDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT s.schedule_id, s.group_id, g.group_name, s.trainer_id, " +
            "u.full_name AS trainer_name, s.day_of_week, s.start_time, " +
            "s.duration_minutes, s.location, s.is_active " +
            "FROM schedule s " +
            "LEFT JOIN sport_groups g ON g.group_id = s.group_id " +
            "LEFT JOIN users u ON u.user_id = s.trainer_id ";

    @Override
    public Schedule findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE s.schedule_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById schedule", e);
        }
        return null;
    }

    @Override
    public List<Schedule> findAll() {
        List<Schedule> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     SELECT_BASE + "ORDER BY s.day_of_week, s.start_time");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll schedule", e);
        }
        return result;
    }

    public List<Schedule> findByGroup(int groupId) {
        List<Schedule> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE s.group_id = ? AND s.is_active ORDER BY s.day_of_week, s.start_time")) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByGroup schedule", e);
        }
        return result;
    }

    public List<Schedule> findByTrainer(int trainerId) {
        List<Schedule> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE s.trainer_id = ? AND s.is_active ORDER BY s.day_of_week, s.start_time")) {
            ps.setInt(1, trainerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByTrainer schedule", e);
        }
        return result;
    }

    public List<Schedule> findByAthlete(int athleteId) {
        List<Schedule> result = new ArrayList<>();
        String sql = SELECT_BASE +
                "JOIN group_members gm ON gm.group_id = s.group_id " +
                "WHERE gm.user_id = ? AND gm.is_active AND s.is_active " +
                "ORDER BY s.day_of_week, s.start_time";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, athleteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByAthlete schedule", e);
        }
        return result;
    }

    @Override
    public boolean save(Schedule s) {
        if (s.getScheduleId() > 0) return update(s);
        return insert(s);
    }

    private boolean insert(Schedule s) {
        String sql = "INSERT INTO schedule (group_id, trainer_id, day_of_week, start_time, " +
                "duration_minutes, location) VALUES (?, ?, ?, ?, ?, ?) RETURNING schedule_id";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getGroupId());
            ps.setInt(2, s.getTrainerId());
            ps.setInt(3, s.getDayOfWeek());
            ps.setTime(4, Time.valueOf(s.getStartTime()));
            ps.setInt(5, s.getDurationMinutes());
            ps.setString(6, s.getLocation());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    s.setScheduleId(rs.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка insert schedule", e);
        }
        return false;
    }

    private boolean update(Schedule s) {
        String sql = "UPDATE schedule SET group_id=?, trainer_id=?, day_of_week=?, " +
                "start_time=?, duration_minutes=?, location=?, is_active=? WHERE schedule_id=?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getGroupId());
            ps.setInt(2, s.getTrainerId());
            ps.setInt(3, s.getDayOfWeek());
            ps.setTime(4, Time.valueOf(s.getStartTime()));
            ps.setInt(5, s.getDurationMinutes());
            ps.setString(6, s.getLocation());
            ps.setBoolean(7, s.isActive());
            ps.setInt(8, s.getScheduleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка update schedule", e);
        }
        return false;
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM schedule WHERE schedule_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete schedule", e);
            return false;
        }
    }

    private Schedule map(ResultSet rs) throws SQLException {
        Schedule s = new Schedule();
        s.setScheduleId(rs.getInt("schedule_id"));
        s.setGroupId(rs.getInt("group_id"));
        s.setGroupName(rs.getString("group_name"));
        s.setTrainerId(rs.getInt("trainer_id"));
        s.setTrainerName(rs.getString("trainer_name"));
        s.setDayOfWeek(rs.getInt("day_of_week"));
        Time t = rs.getTime("start_time");
        if (t != null) s.setStartTime(t.toLocalTime());
        s.setDurationMinutes(rs.getInt("duration_minutes"));
        s.setLocation(rs.getString("location"));
        s.setActive(rs.getBoolean("is_active"));
        return s;
    }
}
