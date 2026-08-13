package com.sport.common.model;

/**
 * Статус заявки на зачисление в группу.
 */
public enum ApplicationStatus {
    PENDING("pending", "На рассмотрении"),
    APPROVED("approved", "Одобрена"),
    REJECTED("rejected", "Отклонена");

    private final String dbValue;
    private final String displayName;

    ApplicationStatus(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() { return dbValue; }
    public String getDisplayName() { return displayName; }

    public static ApplicationStatus fromDb(String value) {
        for (ApplicationStatus s : values()) {
            if (s.dbValue.equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Неизвестный статус заявки: " + value);
    }
}
