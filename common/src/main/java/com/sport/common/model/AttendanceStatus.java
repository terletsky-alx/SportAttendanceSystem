package com.sport.common.model;

/**
 * Статус посещаемости спортсмена на занятии.
 */
public enum AttendanceStatus {
    PRESENT("present", "Присутствует"),
    ABSENT("absent", "Отсутствует"),
    EXCUSED("excused", "Уважительная причина");

    private final String dbValue;
    private final String displayName;

    AttendanceStatus(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() { return dbValue; }
    public String getDisplayName() { return displayName; }

    public static AttendanceStatus fromDb(String value) {
        for (AttendanceStatus s : values()) {
            if (s.dbValue.equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Неизвестный статус посещаемости: " + value);
    }
}
