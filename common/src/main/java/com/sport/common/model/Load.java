package com.sport.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Запись о тренировочной нагрузке спортсмена.
 * load_value = duration_minutes × intensity.coefficient
 */
public class Load implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private int loadId;
    private int sessionId;
    private int userId;
    private String userFullName;
    private int durationMinutes;
    private LoadIntensity intensity;
    private BigDecimal loadValue;
    private String notes;

    public Load() {}

    public Load(int sessionId, int userId, int durationMinutes, LoadIntensity intensity) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.durationMinutes = durationMinutes;
        this.intensity = intensity;
        this.loadValue = BigDecimal.valueOf(durationMinutes * intensity.getCoefficient());
    }

    public int getLoadId() { return loadId; }
    public void setLoadId(int loadId) { this.loadId = loadId; }

    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public LoadIntensity getIntensity() { return intensity; }
    public void setIntensity(LoadIntensity intensity) { this.intensity = intensity; }

    public BigDecimal getLoadValue() { return loadValue; }
    public void setLoadValue(BigDecimal loadValue) { this.loadValue = loadValue; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
