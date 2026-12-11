package client.boundary;

import common.entity.EquipmentStatus;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

/**
 * The quick actions of the details panel, and which ones each status allows.
 * The rules of the story are shown on the screen itself: a forbidden action is a locked button
 * with a short reason, not only an error from the server.
 *
 * <pre>
 * Status now      Main button        Second button
 * Available       Reserve            Out of service
 * Reserved        Release            Out of service (locked: UC-10 2a)
 * Out of service  Back in service    Reserve (locked)
 * </pre>
 */
enum QuickAction {
    RESERVE("Reserve", EquipmentStatus.Reserved, Feather.CHECK_CIRCLE),
    RELEASE("Release", EquipmentStatus.Available, Feather.UNLOCK),
    BACK_IN_SERVICE("Back in service", EquipmentStatus.Available, Feather.TOOL),
    OUT_OF_SERVICE("Out of service", EquipmentStatus.OutOfService, Feather.ALERT_TRIANGLE);

    private final String text;
    // The status the item gets when this action is pressed.
    private final EquipmentStatus target;
    private final Ikon icon;

    QuickAction(String text, EquipmentStatus target, Ikon icon) {
        this.text = text;
        this.target = target;
        this.icon = icon;
    }

    String text() {
        return text;
    }

    EquipmentStatus target() {
        return target;
    }

    Ikon icon() {
        return icon;
    }

    // The action people do most for an item in this status: one click.
    static QuickAction mainFor(EquipmentStatus status) {
        return switch (status) {
            case Available -> RESERVE;
            case Reserved -> RELEASE;
            case OutOfService -> BACK_IN_SERVICE;
        };
    }

    static QuickAction secondFor(EquipmentStatus status) {
        return status == EquipmentStatus.OutOfService ? RESERVE : OUT_OF_SERVICE;
    }

    // Why the second action is locked in this status, or null when it is allowed.
    // The server checks the same rules (ResourceController), so the screen and the server agree.
    static String lockedReason(EquipmentStatus status) {
        return switch (status) {
            case Available -> null;
            case Reserved -> "Reserved for a task: report a fault from the task (UC-10).";
            case OutOfService -> "An item out of service cannot be reserved.";
        };
    }

    // Moving to another station keeps the status. A reserved item belongs to its task,
    // so it moves only after it is released (the server rejects it too).
    static String transferLockedReason(EquipmentStatus status) {
        return status == EquipmentStatus.Reserved ? "Release it first to move it to another station." : null;
    }
}
