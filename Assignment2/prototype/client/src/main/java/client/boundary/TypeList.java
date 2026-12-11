package client.boundary;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The equipment types in the sidebar: "All equipment" and one row per type.
 * Each row shows how many are available out of how many, and a bar of three colors
 * (available, reserved, out of service). A click on a row shows only that type in the table.
 * With a status filter the list from the server has only that status, so a row counts what is shown,
 * for example "2" reserved instead of "3/5" available.
 */
final class TypeList extends VBox {
    private static final double BAR_WIDTH = 160;
    private static final double BAR_HEIGHT = 5;
    private static final int ICON_SIZE = 14;

    private final List<TypeRow> rows = new ArrayList<>();
    private EquipmentType chosenType;
    // What the screen does when a row is clicked (null = all types).
    private Consumer<EquipmentType> onTypeChosen = type -> { };

    TypeList() {
        rows.add(new TypeRow(null));
        for (EquipmentType type : EquipmentType.values()) {
            rows.add(new TypeRow(type));
        }
        getChildren().addAll(rows);
        setSpacing(2);
        showChosen();
    }

    void setOnTypeChosen(Consumer<EquipmentType> onTypeChosen) {
        this.onTypeChosen = onTypeChosen;
    }

    // The type whose row is chosen, or null for "All equipment".
    EquipmentType chosenType() {
        return chosenType;
    }

    // Counts again from the list the table got. statusFilter: the status chip in use (null = all).
    void update(List<Equipment> equipment, EquipmentStatus statusFilter) {
        for (TypeRow row : rows) {
            row.update(equipment, statusFilter);
        }
    }

    // The name of a type, or "All equipment" for null.
    static String nameOf(EquipmentType type) {
        return type == null ? "All equipment" : EquipmentLook.name(type);
    }

    /**
     * One line about the items of a type, for the page title and the rows' tooltips:
     * "5 of 8 available", or with a status filter what is shown, for example "2 reserved".
     */
    static String summary(List<Equipment> equipment, EquipmentType type, EquipmentStatus statusFilter) {
        List<Equipment> mine = ofType(equipment, type);
        if (mine.isEmpty()) {
            return "No items";
        }
        if (statusFilter != null) {
            return mine.size() + " " + statusFilter.displayName().toLowerCase();
        }
        return count(mine, EquipmentStatus.Available) + " of " + mine.size() + " available";
    }

    private static List<Equipment> ofType(List<Equipment> equipment, EquipmentType type) {
        return equipment.stream().filter(e -> type == null || e.getEquipmentType() == type).toList();
    }

    private static long count(List<Equipment> equipment, EquipmentStatus status) {
        return equipment.stream().filter(e -> e.getStatus() == status).count();
    }

    private void choose(EquipmentType type) {
        chosenType = type;
        showChosen();
        onTypeChosen.accept(type);
    }

    private void showChosen() {
        for (TypeRow row : rows) {
            row.paint();
        }
    }

    /** One row: the type's icon, its name and count, and the bar under them. type null = "All equipment". */
    private final class TypeRow extends HBox {
        private final EquipmentType type;
        // Small text; gray, or in the accent color on the chosen row (see paint).
        private final Label count = new Label();
        private final Tooltip tooltip = new Tooltip();
        private final Region available = barPart(Styles.BG_SUCCESS_EMPHASIS);
        private final Region reserved = barPart(Styles.BG_WARNING_EMPHASIS);
        private final Region outOfService = barPart(Styles.BG_DANGER_EMPHASIS);

        TypeRow(EquipmentType type) {
            this.type = type;
            Label name = new Label(nameOf(type));
            name.getStyleClass().add(Styles.TEXT_BOLD);
            count.getStyleClass().add(Styles.TEXT_SMALL);
            HBox nameRow = new HBox(name, new Spacer(), count);
            nameRow.setAlignment(Pos.CENTER_LEFT);

            HBox bar = new HBox(available, reserved, outOfService);
            bar.getStyleClass().add(Styles.BG_NEUTRAL_MUTED);
            bar.setMinSize(BAR_WIDTH, BAR_HEIGHT);
            bar.setMaxSize(BAR_WIDTH, BAR_HEIGHT);

            VBox text = new VBox(5, nameRow, bar);
            HBox.setHgrow(text, Priority.ALWAYS);
            getChildren().addAll(UiKit.iconSquare(type == null ? Feather.LAYERS : EquipmentLook.icon(type),
                    ICON_SIZE, type == null ? Tone.NEUTRAL : Tone.ACCENT), text);
            setSpacing(UiKit.GAP);
            setAlignment(Pos.CENTER_LEFT);
            setPadding(new Insets(7, 10, 7, 10));
            UiKit.round(this);
            setCursor(Cursor.HAND);
            Tooltip.install(this, tooltip);
            setOnMouseClicked(e -> choose(type));
            hoverProperty().addListener((obs, wasHover, isHover) -> paint());
        }

        void update(List<Equipment> all, EquipmentStatus statusFilter) {
            List<Equipment> mine = ofType(all, type);
            long availableCount = count(mine, EquipmentStatus.Available);
            count.setText(statusFilter == null ? availableCount + "/" + mine.size() : String.valueOf(mine.size()));
            tooltip.setText(nameOf(type) + ": " + summary(all, type, statusFilter));
            setWidth(available, availableCount, mine.size());
            setWidth(reserved, count(mine, EquipmentStatus.Reserved), mine.size());
            setWidth(outOfService, count(mine, EquipmentStatus.OutOfService), mine.size());
        }

        // The chosen row has a soft accent background and an accent count; a row under the mouse a gray one.
        void paint() {
            boolean chosen = type == chosenType;
            getStyleClass().removeAll(Styles.BG_ACCENT_SUBTLE, Styles.BG_NEUTRAL_SUBTLE);
            // Gray and accent are never on together: the gray class would win.
            count.getStyleClass().remove(Styles.TEXT_MUTED);
            if (chosen) {
                getStyleClass().add(Styles.BG_ACCENT_SUBTLE);
                Tone.ACCENT.paintText(count);
            } else {
                Tone.clear(count);
                count.getStyleClass().add(Styles.TEXT_MUTED);
                if (isHover()) {
                    getStyleClass().add(Styles.BG_NEUTRAL_SUBTLE);
                }
            }
        }

        // Each part of the bar is as wide as its share of the items.
        private static void setWidth(Region part, long count, int total) {
            double width = total == 0 ? 0 : BAR_WIDTH * count / total;
            part.setMinWidth(width);
            part.setPrefWidth(width);
            part.setMaxWidth(width);
        }

        private static Region barPart(String colorClass) {
            Region part = new Region();
            part.getStyleClass().add(colorClass);
            part.setMinHeight(BAR_HEIGHT);
            return part;
        }
    }
}
