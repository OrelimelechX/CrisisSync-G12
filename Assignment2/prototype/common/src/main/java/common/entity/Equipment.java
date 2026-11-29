package common.entity;

import java.time.LocalDateTime;

/**
 * One row of the Equipment table.
 */
public class Equipment extends Resource
{
    private EquipmentType equipmentType;
    private EquipmentStatus status;
    private int currentStationId;
    private int engineHours;

    // Parameters are in the same order as the table columns.
    public Equipment(int resourceId, EquipmentType equipmentType, EquipmentStatus status, int currentStationId, int engineHours, LocalDateTime lastStatusUpdate, int version) {
        super(resourceId, lastStatusUpdate, version);
        this.equipmentType = equipmentType;
        this.status = status;
        this.engineHours = engineHours;
        this.currentStationId = currentStationId;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    public EquipmentStatus getStatus() {
        return status;
    }

    public int getCurrentStationId() {
        return currentStationId;
    }

    public int getEngineHours() {
        return engineHours;
    }

    @Override
    public boolean isAvailable() {
        // Equipment can be reserved only when its status is Available
        return status == EquipmentStatus.Available;
    }

    public boolean isOutOfService() {
        return status == EquipmentStatus.OutOfService;
    }

    @Override
    public String toString() {
        return "Equipment{" +
                "id=" + getResourceId() +
                ", equipmentType=" + equipmentType +
                ", status=" + status +
                ", currentStationId=" + currentStationId +
                ", engineHours=" + engineHours +
                ", version=" + getVersion() +
                '}';
    }
}
