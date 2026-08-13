package com.sport.server.service;

import com.sport.common.model.*;
import com.sport.server.dao.AttendanceDao;
import com.sport.server.dao.LoadDao;
import com.sport.server.dao.SessionDao;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис учёта посещаемости с автоматическим расчётом нагрузок.
 */
public class AttendanceService {

    private static final Logger log = LoggerFactory.getLogger(AttendanceService.class);
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final LoadDao loadDao = new LoadDao();
    private final SessionDao sessionDao = new SessionDao();

    /**
     * Идемпотентное сохранение посещаемости занятия:
     * 1) удаляются прежние записи attendance/loads для этой сессии,
     * 2) вставляются новые в одной транзакции.
     *
     * Для всех present-спортсменов автоматически создаётся запись нагрузки
     * с интенсивностью MEDIUM (1.5) и длительностью занятия.
     */
    public synchronized boolean saveAttendance(int sessionId, List<Attendance> records,
                                               LoadIntensity defaultIntensity) {
        Session session = sessionDao.findById(sessionId);
        if (session == null) {
            log.warn("Попытка сохранить отметки несуществующего занятия #{}", sessionId);
            return false;
        }
        DBConnection db = DBConnection.getInstance();
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                // удалить старые отметки и нагрузки этой сессии
                try (var ps = c.prepareStatement("DELETE FROM loads WHERE session_id = ?")) {
                    ps.setInt(1, sessionId);
                    ps.executeUpdate();
                }
                try (var ps = c.prepareStatement("DELETE FROM attendance WHERE session_id = ?")) {
                    ps.setInt(1, sessionId);
                    ps.executeUpdate();
                }
                // сохранить новые
                attendanceDao.saveBatchInTx(c, records);

                // сформировать нагрузки для тех, кто present
                List<Load> loads = new ArrayList<>();
                LoadIntensity intensity = defaultIntensity == null ? LoadIntensity.MEDIUM : defaultIntensity;
                for (Attendance a : records) {
                    if (a.getStatus() == AttendanceStatus.PRESENT) {
                        Load l = new Load(sessionId, a.getUserId(), session.getDurationMinutes(), intensity);
                        loads.add(l);
                    }
                }
                if (!loads.isEmpty()) {
                    loadDao.saveBatchInTx(c, loads);
                }
                c.commit();
                log.info("Сохранены отметки занятия #{}: {} записей, {} нагрузок",
                        sessionId, records.size(), loads.size());
                return true;
            } catch (SQLException ex) {
                c.rollback();
                log.error("Ошибка сохранения посещаемости — rollback", ex);
                return false;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            log.error("Ошибка соединения при сохранении посещаемости", ex);
            return false;
        }
    }

    public List<Attendance> getBySession(int sessionId) {
        return attendanceDao.findBySession(sessionId);
    }

    public List<Attendance> getByUser(int userId, java.time.LocalDate from, java.time.LocalDate to) {
        return attendanceDao.findByUser(userId, from, to);
    }
}
