package com.sport.server.dao;

import com.sport.common.model.SportGroup;
import com.sport.common.model.User;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SportGroupDao implements IDao<SportGroup> {

    private static final Logger log = LoggerFactory.getLogger(SportGroupDao.class);
    private final DBConnection db = DBConnection.getInstance();

    private static final String SELECT_BASE =
            "SELECT g.group_id, g.group_name, g.sport_type, g.trainer_id, " +
            "u.full_name AS trainer_name, g.max_members, g.price, g.created_at, " +
            "(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.group_id AND gm.is_active) AS members_count " +
            "FROM sport_groups g LEFT JOIN users u ON u.user_id = g.trainer_id ";

    @Override
    public SportGroup findById(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE g.group_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            log.error("Ошибка findById group", e);
        }
        return null;
    }

    @Override
    public List<SportGroup> findAll() {
        List<SportGroup> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "ORDER BY g.group_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        } catch (SQLException e) {
            log.error("Ошибка findAll groups", e);
        }
        return result;
    }

    public List<SportGroup> findByTrainer(int trainerId) {
        List<SportGroup> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE +
                     "WHERE g.trainer_id = ? ORDER BY g.group_name")) {
            ps.setInt(1, trainerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByTrainer", e);
        }
        return result;
    }

    public List<SportGroup> findByAthlete(int athleteId) {
        List<SportGroup> result = new ArrayList<>();
        String sql = SELECT_BASE +
                "JOIN group_members gm ON gm.group_id = g.group_id " +
                "WHERE gm.user_id = ? AND gm.is_active ORDER BY g.group_name";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, athleteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("Ошибка findByAthlete", e);
        }
        return result;
    }

    @Override
    public boolean save(SportGroup g) {
        if (g.getGroupId() > 0) return update(g);
        return insert(g);
    }

    private boolean insert(SportGroup g) {
        String sql = "INSERT INTO sport_groups (group_name, sport_type, trainer_id, " +
                "max_members, price) VALUES (?, ?, ?, ?, ?) RETURNING group_id";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, g.getGroupName());
            ps.setString(2, g.getSportType());
            ps.setInt(3, g.getTrainerId());
            ps.setInt(4, g.getMaxMembers());
            ps.setBigDecimal(5, g.getPrice());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    g.setGroupId(rs.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка insert group", e);
        }
        return false;
    }

    private boolean update(SportGroup g) {
        String sql = "UPDATE sport_groups SET group_name=?, sport_type=?, trainer_id=?, " +
                "max_members=?, price=? WHERE group_id=?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, g.getGroupName());
            ps.setString(2, g.getSportType());
            ps.setInt(3, g.getTrainerId());
            ps.setInt(4, g.getMaxMembers());
            ps.setBigDecimal(5, g.getPrice());
            ps.setInt(6, g.getGroupId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка update group", e);
        }
        return false;
    }

    @Override
    public boolean delete(int id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM sport_groups WHERE group_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка delete group", e);
            return false;
        }
    }

    /** Список спортсменов группы. */
    public List<User> getMembers(int groupId) {
        List<User> result = new ArrayList<>();
        String sql = "SELECT u.user_id, u.username, u.full_name, u.email, u.phone, " +
                "u.birth_date, u.role, u.created_at, u.is_active " +
                "FROM users u JOIN group_members gm ON gm.user_id = u.user_id " +
                "WHERE gm.group_id = ? AND gm.is_active ORDER BY u.full_name";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User u = new User();
                    u.setUserId(rs.getInt("user_id"));
                    u.setUsername(rs.getString("username"));
                    u.setFullName(rs.getString("full_name"));
                    u.setEmail(rs.getString("email"));
                    u.setPhone(rs.getString("phone"));
                    Date bd = rs.getDate("birth_date");
                    u.setBirthDate(bd == null ? null : bd.toLocalDate());
                    u.setRole(com.sport.common.model.UserRole.fromDb(rs.getString("role")));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) u.setCreatedAt(ts.toLocalDateTime());
                    u.setActive(rs.getBoolean("is_active"));
                    result.add(u);
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка getMembers", e);
        }
        return result;
    }

    public boolean addMember(int groupId, int userId) {
        String sql = "INSERT INTO group_members (group_id, user_id) VALUES (?, ?) " +
                "ON CONFLICT (group_id, user_id) DO UPDATE SET is_active = TRUE";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Ошибка addMember", e);
            return false;
        }
    }

    private SportGroup map(ResultSet rs) throws SQLException {
        SportGroup g = new SportGroup();
        g.setGroupId(rs.getInt("group_id"));
        g.setGroupName(rs.getString("group_name"));
        g.setSportType(rs.getString("sport_type"));
        g.setTrainerId(rs.getInt("trainer_id"));
        g.setTrainerName(rs.getString("trainer_name"));
        g.setMaxMembers(rs.getInt("max_members"));
        g.setPrice(rs.getBigDecimal("price"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) g.setCreatedAt(ts.toLocalDateTime());
        g.setCurrentMembersCount(rs.getInt("members_count"));
        return g;
    }
}
