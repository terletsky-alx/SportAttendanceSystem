package com.sport.common.model;

/**
 * Роли пользователей в системе.
 */
public enum UserRole {
    ADMIN("admin"),
    TRAINER("trainer"),
    ATHLETE("athlete");

    private final String dbValue;

    UserRole(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static UserRole fromDb(String value) {
        for (UserRole r : values()) {
            if (r.dbValue.equalsIgnoreCase(value)) return r;
        }
        throw new IllegalArgumentException("Неизвестная роль: " + value);
    }
}
