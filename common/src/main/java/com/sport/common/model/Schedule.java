package com.sport.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;

/**
 * Расписание регулярных занятий группы.
 */
public class Schedule implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private int scheduleId;
    private int groupId;
    private String groupName;
    private int trainerId;
    private String trainerName;
    private int dayOfWeek; // 1..7 (понедельник..воскресенье)
    private LocalTime startTime;
    private int durationMinutes;
    private String location;
    private boolean active;

    public Schedule() {}

    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }

    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public int getTrainerId() { return trainerId; }
    public void setTrainerId(int trainerId) { this.trainerId = trainerId; }

    public String getTrainerName() { return trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getDayName() {
        String[] days = {"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье"};
        return (dayOfWeek >= 1 && dayOfWeek <= 7) ? days[dayOfWeek - 1] : "?";
    }
}
