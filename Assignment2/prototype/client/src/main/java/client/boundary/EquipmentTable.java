package client.boundary;

import atlantafx.base.theme.Styles;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * The equipment table (equipmentTable in the class diagram): one row per item, with a colored status,
 * a type icon, stripes, and sorting by a click on a column title.
 * It also filters locally by type and by the search text, keeps the selected item selected
 * when a new list arrives, and makes a row blink when another client changed it.
 */
class EquipmentTable extends TableView<Equipment> {
    // How long a changed row blinks after a live update.
    private static final Duration FLASH_STEP = Duration.millis(220);
    private static final Duration FLASH_WINDOW = Duration.seconds(2);

    // The list from the server; the table shows it filtered and sorted.
    private final ObservableList<Equipment> serverItems = FXCollections.observableArrayList();
    private final FilteredList<Equipment> filtered = new FilteredList<>(serverItems);
    private EquipmentType typeFilter;
    private String searchText = "";

    // The item the user chose. A refresh does not clear it: it moves to the same item in the new list.
    private final ReadOnlyObjectWrapper<Equipment> selectedEquipment = new ReadOnlyObjectWrapper<>();
    private boolean refreshing;
    // Items another client just changed. Their rows blink once when they are drawn.
    private final Set<Integer> justChanged = new HashSet<>();

    EquipmentTable() {
        // Sorting: the sorted list follows the column the user clicked.
        SortedList<Equipment> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(comparatorProperty());
        setItems(sorted);

        // Sized to fit the room between the sidebar and the details panel; the last column takes what is left.
        TableColumn<Equipment, Integer> item = column("Item", Equipment::getResourceId, 55);
        TableColumn<Equipment, EquipmentType> type = column("Type", Equipment::getEquipmentType, 120);
        TableColumn<Equipment, EquipmentStatus> status = column("Status", Equipment::getStatus, 120);
        TableColumn<Equipment, Integer> station = column("Station", Equipment::getCurrentStationId, 65);
        TableColumn<Equipment, Integer> hours = column("Engine hours", Equipment::getEngineHours, 110);
        // The longest title: when the table is narrow the other columns give way, not this one.
        hours.setMinWidth(110);
        TableColumn<Equipment, LocalDateTime> updated = column("Last update", Equipment::getLastStatusUpdate, 105);
        type.setCellFactory(c -> new TypeCell());
        status.setCellFactory(c -> new StatusCell());
        updated.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime time, boolean empty) {
                super.updateItem(time, empty);
                setText(empty ? null : EquipmentLook.dateTime(time));
            }
        });
        getColumns().addAll(List.of(item, type, status, station, hours, updated));

        setColumnResizePolicy(CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        getStyleClass().add(Styles.STRIPED);
        setPlaceholder(UiKit.emptyState(Feather.INBOX, "No equipment matches the filters."));
        setRowFactory(table -> new FlashRow());

        getSelectionModel().selectedItemProperty().addListener((obs, oldItem, newItem) -> {
            if (!refreshing) {
                selectedEquipment.set(newItem);
            }
        });
    }

    // The chosen item, with the newest version that arrived from the server. null = nothing chosen.
    ReadOnlyObjectProperty<Equipment> selectedEquipmentProperty() {
        return selectedEquipment.getReadOnlyProperty();
    }

    // Shows a new list from the server. The chosen item stays chosen (found again by its number),
    // so its version is the new one. If it is no longer in the list, nothing is chosen.
    void setEquipment(List<Equipment> equipment) {
        keepSelection(() -> serverItems.setAll(equipment));
    }

    // Only this type (null = all types). Local: the server list is not asked again.
    void setTypeFilter(EquipmentType type) {
        typeFilter = type;
        applyFilters();
    }

    // Only items whose number or type contains this text.
    void setSearchText(String text) {
        searchText = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        applyFilters();
    }

    // The rows of these items blink once, the next time they are drawn (right after the new list arrives).
    void flash(List<Integer> equipmentIds) {
        justChanged.addAll(equipmentIds);
        // An item that is not shown (filtered out) does not blink later by surprise.
        PauseTransition forget = new PauseTransition(FLASH_WINDOW);
        forget.setOnFinished(e -> justChanged.removeAll(equipmentIds));
        forget.play();
    }

    private void applyFilters() {
        keepSelection(() -> filtered.setPredicate(this::matches));
    }

    private boolean matches(Equipment equipment) {
        if (typeFilter != null && equipment.getEquipmentType() != typeFilter) {
            return false;
        }
        return searchText.isEmpty()
                || String.valueOf(equipment.getResourceId()).contains(searchText)
                || EquipmentLook.name(equipment.getEquipmentType()).toLowerCase(Locale.ROOT).contains(searchText);
    }

    // Changes the rows, then chooses the same item again by its number.
    // While the rows change, JavaFX clears the selection for a moment; that moment is not reported.
    private void keepSelection(Runnable changeRows) {
        Equipment before = selectedEquipment.get();
        refreshing = true;
        try {
            changeRows.run();
            Equipment again = before == null ? null : getItems().stream()
                    .filter(e -> e.getResourceId() == before.getResourceId())
                    .findFirst().orElse(null);
            if (again == null) {
                getSelectionModel().clearSelection();
            } else {
                getSelectionModel().select(again);
            }
        } finally {
            refreshing = false;
        }
        selectedEquipment.set(getSelectionModel().getSelectedItem());
    }

    private static <T> TableColumn<Equipment, T> column(String title, Function<Equipment, T> value, double width) {
        TableColumn<Equipment, T> column = new TableColumn<>(title);
        column.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(value.apply(row.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    /** The status as a colored badge with its name. The badge is built once; JavaFX reuses the cell. */
    private static final class StatusCell extends TableCell<Equipment, EquipmentStatus> {
        private final Label badge = UiKit.badge("", Tone.NEUTRAL);

        @Override
        protected void updateItem(EquipmentStatus status, boolean empty) {
            super.updateItem(status, empty);
            setText(null);
            if (empty || status == null) {
                setGraphic(null);
                return;
            }
            badge.setText(status.displayName());
            EquipmentLook.tone(status).paint(badge);
            setGraphic(badge);
        }
    }

    /** The type with its icon, for example a truck and "Fire truck". */
    private static final class TypeCell extends TableCell<Equipment, EquipmentType> {
        private final FontIcon icon = UiKit.icon(Feather.BOX, 14);

        @Override
        protected void updateItem(EquipmentType type, boolean empty) {
            super.updateItem(type, empty);
            if (empty || type == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            icon.setIconCode(EquipmentLook.icon(type));
            setText(EquipmentLook.name(type));
            setGraphic(icon);
        }
    }

    /** A row that blinks (fades out and in twice) when another client changed its item. No color: works in both themes. */
    private final class FlashRow extends TableRow<Equipment> {
        private final FadeTransition blink = new FadeTransition(FLASH_STEP, this);
        // The item this row is blinking for, or -1.
        private int blinkingId = -1;

        FlashRow() {
            blink.setFromValue(1);
            blink.setToValue(0.3);
            blink.setAutoReverse(true);
            blink.setCycleCount(4);
            blink.setOnFinished(e -> blinkingId = -1);
        }

        @Override
        protected void updateItem(Equipment equipment, boolean empty) {
            super.updateItem(equipment, empty);
            int id = empty || equipment == null ? -1 : equipment.getResourceId();
            // JavaFX reuses rows: a row that now shows another item stops blinking.
            if (blinkingId != -1 && id != blinkingId) {
                blink.stop();
                setOpacity(1);
                blinkingId = -1;
            }
            if (id != -1 && justChanged.remove(id)) {
                blinkingId = id;
                blink.playFromStart();
            }
        }
    }
}
