package common.protocol;

/**
 * Message kinds used by the prototype.
 */
public enum MessageType {
    // Client asks for the equipment list (READ).
    GetEquipment,
    // Client changes the status or station of one item (WRITE).
    UpdateEquipmentStatus,
    // Server tells all clients that data changed.
    Update
}
