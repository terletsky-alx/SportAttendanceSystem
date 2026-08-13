package com.sport.server.service;

import com.sport.common.model.SportGroup;
import com.sport.server.dao.AttendanceDao;
import com.sport.server.dao.LoadDao;
import com.sport.server.dao.SportGroupDao;
import com.sport.server.dao.UserDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Сервис расчёта статистики нагрузок и посещаемости.
 * Реализует алгоритм 3.6 из ПЗ.
 */
public class StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsService.class);
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final LoadDao loadDao = new LoadDao();
    private final SportGroupDao groupDao = new SportGroupDao();
    private final UserDao userDao = new UserDao();

    /**
     * Статистика по конкретной группе за период.
     */
    public Map<String, Object> getGroupStatistics(int groupId, LocalDate from, LocalDate to) {
        Map<String, Object> stats = new LinkedHashMap<>();
        SportGroup g = groupDao.findById(groupId);
        if (g == null) {
            stats.put("error", "Группа не найдена");
            return stats;
        }
        double attendanceRate = attendanceDao.getAttendanceRate(groupId, from, to);
        double trainerHours = loadDao.getTrainerHours(g.getTrainerId(), from, to);

        Map<String, Double> athleteHours = new LinkedHashMap<>();
        groupDao.getMembers(groupId).forEach(u ->
                athleteHours.put(u.getFullName(), loadDao.getTotalHoursByUser(u.getUserId(), from, to)));

        stats.put("groupName", g.getGroupName());
        stats.put("sportType", g.getSportType());
        stats.put("trainerName", g.getTrainerName());
        stats.put("attendanceRate", attendanceRate);
        stats.put("trainerHours", trainerHours);
        stats.put("athleteHours", athleteHours);
        stats.put("from", from);
        stats.put("to", to);
        return stats;
    }

    /**
     * Общая статистика по системе (для админ-панели).
     */
    public Map<String, Object> getOverview(LocalDate from, LocalDate to) {
        Map<String, Object> overview = new HashMap<>();
        List<SportGroup> groups = groupDao.findAll();

        int totalAthletes = userDao.findByRole(com.sport.common.model.UserRole.ATHLETE).size();
        int totalTrainers = userDao.findByRole(com.sport.common.model.UserRole.TRAINER).size();

        double sumRate = 0;
        int counted = 0;
        Map<String, Map<String, Object>> perGroup = new LinkedHashMap<>();
        for (SportGroup g : groups) {
            double rate = attendanceDao.getAttendanceRate(g.getGroupId(), from, to);
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("sportType", g.getSportType());
            info.put("trainerName", g.getTrainerName());
            info.put("members", g.getCurrentMembersCount());
            info.put("attendanceRate", rate);
            perGroup.put(g.getGroupName(), info);
            if (g.getCurrentMembersCount() > 0) {
                sumRate += rate;
                counted++;
            }
        }
        double avgRate = counted == 0 ? 0.0 : sumRate / counted;

        overview.put("totalGroups", groups.size());
        overview.put("totalAthletes", totalAthletes);
        overview.put("totalTrainers", totalTrainers);
        overview.put("averageAttendance", avgRate);
        overview.put("perGroup", perGroup);
        overview.put("from", from);
        overview.put("to", to);
        return overview;
    }
}
