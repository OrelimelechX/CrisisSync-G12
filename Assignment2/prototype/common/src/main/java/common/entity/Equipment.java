package common.entity;

import java.time.LocalDateTime;

/**
 * One row of the Equipment table.
 */
public class Equipment extends Resource {
    private final EquipmentType equipmentType;
    private final EquipmentStatus status;
    private final int currentStationId;
    private final int engineHours;

    // Parameters are in the same order as the table columns.
    public Equipment(int resourceId, EquipmentType equipmentType, EquipmentStatus status, int currentStationId,
                     int engineHours, LocalDateTime lastStatusUpdate, int version) {
        super(resourceId, lastStatusUpdate, version);
        this.equipmentType = equipmentType;
        this.status = status;
        this.currentStationId = currentStationId;
        this.engineHours = engineHours;
    }

    // Returns a copy with a new status and station. The version stays the same,
    // so the UPDATE succeeds only if nobody changed the row in the meantime.
    public Equipment withStatus(EquipmentStatus newStatus, int newStationId) {
        return new Equipment(getResourceId(), equipmentType, newStatus, newStationId,
                engineHours, getLastStatusUpdate(), getVersion());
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
        // Equipment can be reserved only when its status is Available.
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
