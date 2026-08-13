package com.sport.common.protocol;

/**
 * Команды клиент-серверного протокола.
 */
public enum Command {
    // Аутентификация
    LOGIN,
    REGISTER,
    LOGOUT,
    CHANGE_PASSWORD,

    // Группы
    GET_ALL_GROUPS,
    GET_GROUPS_BY_TRAINER,
    GET_GROUPS_BY_ATHLETE,
    CREATE_GROUP,
    UPDATE_GROUP,
    DELETE_GROUP,
    GET_GROUP_MEMBERS,

    // Расписание
    GET_SCHEDULE_BY_GROUP,
    GET_SCHEDULE_BY_TRAINER,
    GET_SCHEDULE_BY_ATHLETE,
    CREATE_SCHEDULE,
    DELETE_SCHEDULE,

    // Занятия / Сессии
    START_SESSION,
    GET_SESSIONS_BY_GROUP,

    // Посещаемость + нагрузки
    SAVE_ATTENDANCE,
    GET_ATTENDANCE_BY_SESSION,
    GET_ATTENDANCE_BY_USER,

    // Статистика
    GET_STATISTICS_BY_GROUP,
    GET_STATISTICS_BY_TRAINER,
    GET_STATISTICS_OVERVIEW,

    // Пользователи (для админа)
    GET_ALL_USERS,
    GET_USERS_BY_ROLE,
    UPDATE_USER,
    DELETE_USER,

    // Заявки
    SUBMIT_APPLICATION,
    GET_PENDING_APPLICATIONS,
    APPROVE_APPLICATION,
    REJECT_APPLICATION
}
