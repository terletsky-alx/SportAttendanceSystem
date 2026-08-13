package com.sport.server.handler;

import com.sport.common.model.*;
import com.sport.common.protocol.Command;
import com.sport.common.protocol.Request;
import com.sport.common.protocol.Response;
import com.sport.server.dao.*;
import com.sport.server.service.AttendanceService;
import com.sport.server.service.AuthService;
import com.sport.server.service.GroupService;
import com.sport.server.service.StatisticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Обработчик одного клиентского подключения. Запускается в отдельном потоке.
 * Изолирует пользовательскую сессию через локальные поля экземпляра.
 */
public class ClientHandler implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(ClientHandler.class);

    private final Socket socket;
    private final AuthService authService = new AuthService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final StatisticsService statisticsService = new StatisticsService();
    private final GroupService groupService = new GroupService();

    private final UserDao userDao = new UserDao();
    private final SportGroupDao groupDao = new SportGroupDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final SessionDao sessionDao = new SessionDao();
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final ApplicationDao applicationDao = new ApplicationDao();

    // изолированная сессия
    private User currentUser;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        log.info("Новое подключение: {}", socket.getRemoteSocketAddress());
        try (ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream())) {

            while (!socket.isClosed()) {
                Object obj;
                try {
                    obj = in.readObject();
                } catch (IOException eof) {
                    break; // клиент отключился
                }
                if (!(obj instanceof Request request)) {
                    out.writeObject(Response.error("Некорректный формат запроса"));
                    out.flush();
                    continue;
                }
                Response response = handleRequest(request);
                out.writeObject(response);
                out.reset(); // важно для повторных запросов с теми же ссылками
                out.flush();
            }
        } catch (IOException | ClassNotFoundException e) {
            log.info("Клиент отключился: {}", e.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
            log.info("Соединение закрыто");
        }
    }

    private Response handleRequest(Request req) {
        try {
            log.debug("Запрос: {} от userId={}", req.getCommand(), req.getUserId());
            return switch (req.getCommand()) {
                case LOGIN -> handleLogin(req);
                case REGISTER -> handleRegister(req);
                case LOGOUT -> { currentUser = null; yield Response.ok("Выход выполнен", null); }
                case CHANGE_PASSWORD -> handleChangePassword(req);

                case GET_ALL_GROUPS -> Response.ok(groupDao.findAll());
                case GET_GROUPS_BY_TRAINER -> {
                    requireAuth();
                    yield Response.ok(groupDao.findByTrainer(currentUser.getUserId()));
                }
                case GET_GROUPS_BY_ATHLETE -> {
                    requireAuth();
                    yield Response.ok(groupDao.findByAthlete(currentUser.getUserId()));
                }
                case CREATE_GROUP -> {
                    requireRole(UserRole.ADMIN);
                    SportGroup g = req.getParam("group");
                    yield Response.ok("Группа создана", groupService.createGroup(g));
                }
                case UPDATE_GROUP -> {
                    requireRole(UserRole.ADMIN);
                    SportGroup g = req.getParam("group");
                    yield groupService.updateGroup(g)
                            ? Response.ok("Группа обновлена", g)
                            : Response.error("Не удалось обновить группу");
                }
                case DELETE_GROUP -> {
                    requireRole(UserRole.ADMIN);
                    int gid = req.getIntParam("groupId");
                    yield groupService.deleteGroup(gid)
                            ? Response.ok("Группа удалена", null)
                            : Response.error("Не удалось удалить группу");
                }
                case GET_GROUP_MEMBERS -> {
                    requireAuth();
                    int gid = req.getIntParam("groupId");
                    yield Response.ok(groupDao.getMembers(gid));
                }

                case GET_SCHEDULE_BY_GROUP -> Response.ok(scheduleDao.findByGroup(req.getIntParam("groupId")));
                case GET_SCHEDULE_BY_TRAINER -> {
                    requireAuth();
                    yield Response.ok(scheduleDao.findByTrainer(currentUser.getUserId()));
                }
                case GET_SCHEDULE_BY_ATHLETE -> {
                    requireAuth();
                    yield Response.ok(scheduleDao.findByAthlete(currentUser.getUserId()));
                }
                case CREATE_SCHEDULE -> {
                    requireRole(UserRole.ADMIN, UserRole.TRAINER);
                    Schedule s = req.getParam("schedule");
                    yield scheduleDao.save(s) ? Response.ok("Запись расписания создана", s)
                            : Response.error("Не удалось создать запись расписания");
                }
                case DELETE_SCHEDULE -> {
                    requireRole(UserRole.ADMIN, UserRole.TRAINER);
                    yield scheduleDao.delete(req.getIntParam("scheduleId"))
                            ? Response.ok() : Response.error("Не удалось удалить запись расписания");
                }

                case START_SESSION -> {
                    requireRole(UserRole.TRAINER, UserRole.ADMIN);
                    Session s = req.getParam("session");
                    if (s.getTrainerId() == 0) s.setTrainerId(currentUser.getUserId());
                    if (s.getSessionDate() == null) s.setSessionDate(LocalDate.now());
                    if (s.getStartTime() == null) s.setStartTime(LocalTime.now().withSecond(0).withNano(0));
                    yield sessionDao.save(s) ? Response.ok("Занятие создано", s)
                            : Response.error("Не удалось создать занятие");
                }
                case GET_SESSIONS_BY_GROUP -> {
                    requireAuth();
                    yield Response.ok(sessionDao.findByGroup(req.getIntParam("groupId")));
                }

                case SAVE_ATTENDANCE -> {
                    requireRole(UserRole.TRAINER, UserRole.ADMIN);
                    int sid = req.getIntParam("sessionId");
                    List<Attendance> list = req.getParam("records");
                    LoadIntensity intensity = req.getParam("intensity");
                    yield attendanceService.saveAttendance(sid, list, intensity)
                            ? Response.ok("Посещаемость сохранена", null)
                            : Response.error("Не удалось сохранить посещаемость");
                }
                case GET_ATTENDANCE_BY_SESSION -> {
                    requireAuth();
                    yield Response.ok(attendanceDao.findBySession(req.getIntParam("sessionId")));
                }
                case GET_ATTENDANCE_BY_USER -> {
                    requireAuth();
                    int uid = req.getParam("userId") == null ? currentUser.getUserId() : req.getIntParam("userId");
                    LocalDate from = req.getParam("from");
                    LocalDate to = req.getParam("to");
                    yield Response.ok(attendanceDao.findByUser(uid, from, to));
                }

                case GET_STATISTICS_BY_GROUP -> {
                    requireRole(UserRole.ADMIN, UserRole.TRAINER);
                    int gid = req.getIntParam("groupId");
                    LocalDate from = req.getParam("from");
                    LocalDate to = req.getParam("to");
                    yield Response.ok(statisticsService.getGroupStatistics(gid, from, to));
                }
                case GET_STATISTICS_OVERVIEW -> {
                    requireRole(UserRole.ADMIN);
                    LocalDate from = req.getParam("from");
                    LocalDate to = req.getParam("to");
                    yield Response.ok(statisticsService.getOverview(from, to));
                }
                case GET_STATISTICS_BY_TRAINER -> {
                    requireRole(UserRole.ADMIN, UserRole.TRAINER);
                    LocalDate from = req.getParam("from");
                    LocalDate to = req.getParam("to");
                    Map<String, Object> data = new java.util.LinkedHashMap<>();
                    for (SportGroup g : groupDao.findByTrainer(currentUser.getUserId())) {
                        data.put(g.getGroupName(),
                                statisticsService.getGroupStatistics(g.getGroupId(), from, to));
                    }
                    yield Response.ok(data);
                }

                case GET_ALL_USERS -> {
                    requireRole(UserRole.ADMIN);
                    yield Response.ok(userDao.findAll());
                }
                case GET_USERS_BY_ROLE -> {
                    requireRole(UserRole.ADMIN, UserRole.TRAINER);
                    UserRole r = UserRole.valueOf(req.getStringParam("role"));
                    yield Response.ok(userDao.findByRole(r));
                }
                case UPDATE_USER -> {
                    requireRole(UserRole.ADMIN);
                    User u = req.getParam("user");
                    yield userDao.save(u) ? Response.ok("Пользователь обновлён", u)
                            : Response.error("Не удалось обновить пользователя");
                }
                case DELETE_USER -> {
                    requireRole(UserRole.ADMIN);
                    yield userDao.delete(req.getIntParam("userId"))
                            ? Response.ok() : Response.error("Не удалось удалить пользователя");
                }

                case SUBMIT_APPLICATION -> {
                    requireRole(UserRole.ATHLETE);
                    yield Response.ok("Заявка подана",
                            groupService.submitApplication(currentUser.getUserId(),
                                    req.getIntParam("groupId")));
                }
                case GET_PENDING_APPLICATIONS -> {
                    requireRole(UserRole.ADMIN);
                    yield Response.ok(applicationDao.findByStatus(ApplicationStatus.PENDING));
                }
                case APPROVE_APPLICATION -> {
                    requireRole(UserRole.ADMIN);
                    yield groupService.approveApplication(req.getIntParam("applicationId"))
                            ? Response.ok("Заявка одобрена", null)
                            : Response.error("Не удалось одобрить заявку");
                }
                case REJECT_APPLICATION -> {
                    requireRole(UserRole.ADMIN);
                    yield groupService.rejectApplication(req.getIntParam("applicationId"))
                            ? Response.ok("Заявка отклонена", null)
                            : Response.error("Не удалось отклонить заявку");
                }
            };
        } catch (AuthService.AuthException | GroupService.ServiceException ex) {
            return Response.error(ex.getMessage());
        } catch (SecurityException ex) {
            return Response.error("Доступ запрещён: " + ex.getMessage());
        } catch (Exception ex) {
            log.error("Ошибка обработки команды {}", req.getCommand(), ex);
            return Response.error("Внутренняя ошибка сервера: " + ex.getMessage());
        }
    }

    private Response handleLogin(Request req) throws AuthService.AuthException {
        String username = req.getStringParam("username");
        String password = req.getStringParam("password");
        User u = authService.login(username, password);
        currentUser = u;
        u.setPasswordHash(null); // не отдаём клиенту
        return Response.ok("Добро пожаловать, " + u.getFullName(), u);
    }

    private Response handleRegister(Request req) throws AuthService.AuthException {
        String username = req.getStringParam("username");
        String password = req.getStringParam("password");
        String fullName = req.getStringParam("fullName");
        String email = req.getStringParam("email");
        String phone = req.getStringParam("phone");
        LocalDate birthDate = req.getParam("birthDate");
        String roleStr = req.getStringParam("role");
        UserRole role = roleStr == null ? UserRole.ATHLETE : UserRole.valueOf(roleStr);
        // только админ может регистрировать админов и тренеров
        if ((role == UserRole.ADMIN || role == UserRole.TRAINER)
                && (currentUser == null || currentUser.getRole() != UserRole.ADMIN)) {
            return Response.error("Регистрация в роли " + role + " доступна только администратору");
        }
        User u = authService.register(username, password, fullName, email, phone, birthDate, role);
        u.setPasswordHash(null);
        return Response.ok("Регистрация прошла успешно", u);
    }

    private Response handleChangePassword(Request req) throws AuthService.AuthException {
        requireAuth();
        authService.changePassword(currentUser.getUserId(),
                req.getStringParam("currentPassword"),
                req.getStringParam("newPassword"));
        return Response.ok("Пароль изменён", null);
    }

    private void requireAuth() {
        if (currentUser == null) throw new SecurityException("требуется вход в систему");
    }

    private void requireRole(UserRole... allowed) {
        requireAuth();
        for (UserRole r : allowed) {
            if (currentUser.getRole() == r) return;
        }
        throw new SecurityException("недостаточно прав");
    }
}
