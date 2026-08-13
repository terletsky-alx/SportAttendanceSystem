package com.sport.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Модель спортивной группы.
 */
public class SportGroup implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private int groupId;
    private String groupName;
    private String sportType;
    private int trainerId;
    private String trainerName; // для отображения
    private int maxMembers;
    private BigDecimal price;
    private LocalDateTime createdAt;
    private int currentMembersCount; // вычисляется при выборке

    public SportGroup() {}

    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getSportType() { return sportType; }
    public void setSportType(String sportType) { this.sportType = sportType; }

    public int getTrainerId() { return trainerId; }
    public void setTrainerId(int trainerId) { this.trainerId = trainerId; }

    public String getTrainerName() { return trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }

    public int getMaxMembers() { return maxMembers; }
    public void setMaxMembers(int maxMembers) { this.maxMembers = maxMembers; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getCurrentMembersCount() { return currentMembersCount; }
    public void setCurrentMembersCount(int currentMembersCount) { this.currentMembersCount = currentMembersCount; }

    @Override
    public String toString() {
        return groupName + " (" + sportType + ")";
    }
}
