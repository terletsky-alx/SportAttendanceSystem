package com.sport.server.dao;

import com.sport.common.model.Application;
import com.sport.common.model.ApplicationStatus;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ApplicationDao implements IDao<Application> {

    private static final Logger log = LoggerFactory.getLogger(ApplicationDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT a.application_id, a.user_id, u.full_name AS user_full_name, " +
            "a.group_id, g.group_name, a.status, a.created_at, a.decided_at " +
            "FROM applications a " +
            "LEFT JOIN users u ON u.user_id = a.user_id " +
            "LEFT JOIN sport_groups g ON g.group_id = a.group_id ";

    @Override
    public Application findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE a.application_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById application", e);
        }
        return null;
    }

    @Override
    public List<Application> findAll() {
        List<Application> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "ORDER BY a.created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll applications", e);
        }
        return result;
    }

    public List<Application> findByStatus(ApplicationStatus status) {
        List<Application> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE a.status = ?::application_status ORDER BY a.created_at")) {
            ps.setString(1, status.getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByStatus", e);
        }
        return result;
    }

    public boolean existsActive(int userId, int groupId) {
        String sql = "SELECT 1 FROM applications WHERE user_id = ? AND group_id = ? AND status = 'pending' " +
                "UNION SELECT 1 FROM group_members WHERE user_id = ? AND group_id = ? AND is_active";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, groupId);
            ps.setInt(3, userId);
            ps.setInt(4, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Ошибка existsActive application", e);
            return false;
        }
    }

    @Override
    public boolean save(Application a) {
        if (a.getApplicationId() > 0) {
            return updateStatus(a.getApplicationId(), a.getStatus());
        }
        String sql = "INSERT INTO applications (user_id, group_id, status) " +
                "VALUES (?, ?, ?::application_status) RETURNING application_id";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, a.getUserId());
            ps.setInt(2, a.getGroupId());
            ps.setString(3, (a.getStatus() == null ? ApplicationStatus.PENDING : a.getStatus()).getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setApplicationId(rs.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка insert application", e);
        }
        return false;
    }

    public boolean updateStatus(int applicationId, ApplicationStatus status) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE applications SET status=?::application_status, decided_at=CURRENT_TIMESTAMP WHERE application_id=?")) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, applicationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка updateStatus", e);
            return false;
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM applications WHERE application_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete application", e);
            return false;
        }
    }

    private Application map(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.setApplicationId(rs.getInt("application_id"));
        a.setUserId(rs.getInt("user_id"));
        a.setUserFullName(rs.getString("user_full_name"));
        a.setGroupId(rs.getInt("group_id"));
        a.setGroupName(rs.getString("group_name"));
        a.setStatus(ApplicationStatus.fromDb(rs.getString("status")));
        Timestamp t1 = rs.getTimestamp("created_at");
        if (t1 != null) a.setCreatedAt(t1.toLocalDateTime());
        Timestamp t2 = rs.getTimestamp("decided_at");
        if (t2 != null) a.setDecidedAt(t2.toLocalDateTime());
        return a;
    }
}
