package com.sport.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Запись о посещаемости спортсменом конкретного занятия.
 */
public class Attendance implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private int attendanceId;
    private int sessionId;
    private int userId;
    private String userFullName; // для отображения
    private AttendanceStatus status;
    private LocalDateTime markedAt;

    public Attendance() {}

    public Attendance(int sessionId, int userId, AttendanceStatus status) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.status = status;
    }

    public int getAttendanceId() { return attendanceId; }
    public void setAttendanceId(int attendanceId) { this.attendanceId = attendanceId; }

    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceStatus status) { this.status = status; }

    public LocalDateTime getMarkedAt() { return markedAt; }
    public void setMarkedAt(LocalDateTime markedAt) { this.markedAt = markedAt; }
}
