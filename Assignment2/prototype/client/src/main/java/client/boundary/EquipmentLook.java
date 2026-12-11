package client.boundary;

import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.ui.Tone;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * How equipment looks on the client's screens, in one place: the color of each status,
 * the icon and the short name of each type, and how a date is written.
 * The table, the type list and the details panel all use it, so they always agree.
 */
final class EquipmentLook {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private EquipmentLook() {
    }

    // Available = green, Reserved = yellow, Out of service = red. Always together with the word (NFR-USA-02).
    static Tone tone(EquipmentStatus status) {
        return switch (status) {
            case Available -> Tone.SUCCESS;
            case Reserved -> Tone.WARNING;
            case OutOfService -> Tone.DANGER;
        };
    }

    static Ikon icon(EquipmentType type) {
        return switch (type) {
            case Ambulance -> Feather.PLUS_SQUARE;
            case FireTruck -> Feather.TRUCK;
            case Bulldozer -> Feather.TOOL;
            case DecontaminationTent -> Feather.HOME;
            case Generator -> Feather.ZAP;
        };
    }

    // The name people read: "Fire truck", not "FireTruck".
    static String name(EquipmentType type) {
        return switch (type) {
            case Ambulance -> "Ambulance";
            case FireTruck -> "Fire truck";
            case Bulldozer -> "Bulldozer";
            case DecontaminationTent -> "Decon tent";
            case Generator -> "Generator";
        };
    }

    // For example "08/12 14:03".
    static String dateTime(LocalDateTime time) {
        return time == null ? "" : time.format(DATE_TIME);
    }
}
