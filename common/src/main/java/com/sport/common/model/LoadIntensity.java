package com.sport.common.model;

/**
 * Интенсивность тренировочной нагрузки с соответствующим коэффициентом.
 */
public enum LoadIntensity {
    LOW("low", "Низкая", 1.0),
    MEDIUM("medium", "Средняя", 1.5),
    HIGH("high", "Высокая", 2.0);

    private final String dbValue;
    private final String displayName;
    private final double coefficient;

    LoadIntensity(String dbValue, String displayName, double coefficient) {
        this.dbValue = dbValue;
        this.displayName = displayName;
        this.coefficient = coefficient;
    }

    public String getDbValue() { return dbValue; }
    public String getDisplayName() { return displayName; }
    public double getCoefficient() { return coefficient; }

    public static LoadIntensity fromDb(String value) {
        for (LoadIntensity i : values()) {
            if (i.dbValue.equalsIgnoreCase(value)) return i;
        }
        throw new IllegalArgumentException("Неизвестная интенсивность: " + value);
    }
}
