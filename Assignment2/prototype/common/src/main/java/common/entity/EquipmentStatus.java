package common.entity;

/**
 * Status of equipment. Values match the status column.
 */
public enum EquipmentStatus {
    Available("Available"),
    Reserved("Reserved"),
    OutOfService("Out of service");

    // The name people read, in screens and in messages ("Out of service", not "OutOfService").
    private final String displayName;

    EquipmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
