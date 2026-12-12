package client.boundary;

import atlantafx.base.controls.Card;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * The panel to the right of the table: the chosen item's details, the quick actions for its status,
 * moving it to another station, and the result of the last action (saved, conflict, not allowed).
 * The result is shown here and not in a window that blocks the whole screen.
 * The panel only shows and reports clicks; the screen decides what to send to the server.
 */
final class DetailsPanel extends Card {
    private static final double WIDTH = 330;
    private static final String SAVING_TEXT = "Saving…";

    // Header: the type icon, the type name, the item number and the status.
    private final Label typeIcon = UiKit.iconSquare(Feather.BOX, 20, Tone.ACCENT);
    private final Label typeName = new Label();
    private final Label itemNumber = UiKit.caption("");
    private final Label statusBadge = UiKit.badge("", Tone.NEUTRAL);
    // Details.
    private final Label station = new Label();
    private final Label engineHours = new Label();
    private final Label lastUpdate = new Label();
    private final Label version = new Label();
    // Quick actions, and why the second one is locked.
    private final Button mainButton = new Button("", UiKit.buttonIcon(Feather.CHECK));
    private final Button secondButton = new Button("", UiKit.buttonIcon(Feather.CHECK));
    private final Label lockedHint = UiKit.hint("");
    // A new station: used by Move, and also by a quick action when it is filled (for example: reserve for station 2).
    private final CustomTextField stationField = UiKit.textField("Station number", Feather.MAP_PIN);
    private final Button transferButton = new Button("Move", UiKit.buttonIcon(Feather.ARROW_RIGHT));
    private final Label transferHint = UiKit.hint("");
    // The result of the last action, with a close button.
    private final ResultMessage message = new ResultMessage();

    private final VBox content;
    private final Label emptyState = UiKit.emptyState(Feather.MOUSE_POINTER,
            "Choose an item in the table to see its details and actions.");

    private Equipment equipment;
    // The button the user pressed, while the server has not answered yet. null = not waiting.
    private Button savingButton;
    // What the screen does on a click. Returns true when the request was sent.
    private Predicate<EquipmentStatus> onStatusAction = status -> false;
    private BooleanSupplier onTransfer = () -> false;

    DetailsPanel() {
        typeName.getStyleClass().add(Styles.TITLE_4);
        HBox header = new HBox(UiKit.GAP, typeIcon, new VBox(2, typeName, itemNumber), new Spacer(), statusBadge);
        header.setAlignment(Pos.CENTER_LEFT);

        // Two by two: station and engine hours, last update and version.
        GridPane facts = new GridPane(UiKit.GAP * 2, UiKit.GAP);
        facts.add(fact("Station", Feather.MAP_PIN, station), 0, 0);
        facts.add(fact("Engine hours", Feather.ACTIVITY, engineHours), 1, 0);
        facts.add(fact("Last update", Feather.CLOCK, lastUpdate), 0, 1);
        facts.add(fact("Version", Feather.HASH, version), 1, 1);

        mainButton.setMaxWidth(Double.MAX_VALUE);
        secondButton.setMaxWidth(Double.MAX_VALUE);
        secondButton.getStyleClass().add(Styles.BUTTON_OUTLINED);
        HBox.setHgrow(mainButton, Priority.ALWAYS);
        HBox.setHgrow(secondButton, Priority.ALWAYS);
        HBox actions = new HBox(UiKit.SMALL_GAP, mainButton, secondButton);
        mainButton.setOnAction(e -> pressed(mainButton, QuickAction.mainFor(equipment.getStatus()).target()));
        secondButton.setOnAction(e -> pressed(secondButton, QuickAction.secondFor(equipment.getStatus()).target()));
        lockedHint.managedProperty().bind(lockedHint.visibleProperty());

        stationField.setPrefColumnCount(8);
        HBox.setHgrow(stationField, Priority.ALWAYS);
        transferButton.setOnAction(e -> {
            if (savingButton == null && onTransfer.getAsBoolean()) {
                setSaving(transferButton);
            }
        });
        // Enter in the station field moves the item, like the button.
        stationField.setOnAction(e -> transferButton.fire());
        transferHint.managedProperty().bind(transferHint.visibleProperty());
        HBox transferRow = new HBox(UiKit.SMALL_GAP, stationField, transferButton);

        content = new VBox(UiKit.GAP, header, facts, new Separator(),
                UiKit.caption("Quick actions"), actions, lockedHint,
                UiKit.caption("Station (for Move or a quick action)"), transferRow, transferHint);

        // The message stays visible also when no item is chosen (for example after a conflict
        // the item may leave the filtered list). Only one of emptyState / content takes room.
        emptyState.managedProperty().bind(emptyState.visibleProperty());
        content.managedProperty().bind(content.visibleProperty());
        VBox body = new VBox(UiKit.GAP, message, emptyState, content);
        // On a small window the panel scrolls instead of cutting its bottom off.
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add(Tweaks.EDGE_TO_EDGE);
        setHeader(UiKit.title("Details", Feather.INFO));
        setBody(scroll);
        setPrefWidth(WIDTH);
        setMinWidth(WIDTH);
        setMaxWidth(WIDTH);
        show(null);
    }

    // stationField in the class diagram: the screen reads the station typed here.
    TextField stationField() {
        return stationField;
    }

    void setOnStatusAction(Predicate<EquipmentStatus> onStatusAction) {
        this.onStatusAction = onStatusAction;
    }

    void setOnTransfer(BooleanSupplier onTransfer) {
        this.onTransfer = onTransfer;
    }

    // Shows an item (null = nothing chosen). Called again with the newer copy after every refresh.
    void show(Equipment newEquipment) {
        boolean otherItem = equipment == null || newEquipment == null
                || equipment.getResourceId() != newEquipment.getResourceId();
        equipment = newEquipment;
        if (otherItem) {
            // The message and the typed station were about the item shown before.
            message.hide();
            stationField.clear();
        }
        emptyState.setVisible(equipment == null);
        content.setVisible(equipment != null);
        if (equipment == null) {
            return;
        }
        EquipmentStatus status = equipment.getStatus();
        ((FontIcon) typeIcon.getGraphic()).setIconCode(EquipmentLook.icon(equipment.getEquipmentType()));
        typeName.setText(EquipmentLook.name(equipment.getEquipmentType()));
        itemNumber.setText("Item " + equipment.getResourceId());
        statusBadge.setText(status.displayName());
        EquipmentLook.tone(status).paint(statusBadge);
        station.setText(String.valueOf(equipment.getCurrentStationId()));
        engineHours.setText(String.valueOf(equipment.getEngineHours()));
        lastUpdate.setText(EquipmentLook.dateTime(equipment.getLastStatusUpdate()));
        version.setText(String.valueOf(equipment.getVersion()));
        refreshButtons();
    }

    // True while waiting for the server's answer to a click here.
    boolean isSaving() {
        return savingButton != null;
    }

    // The server answered: the buttons work again.
    void setIdle() {
        savingButton = null;
        refreshButtons();
    }

    // The result of the last action, in its color: green saved, red conflict, yellow not allowed.
    void showMessage(Tone tone, String title, String text) {
        message.show(tone, title, text);
    }

    void clearMessage() {
        message.hide();
    }

    private void pressed(Button button, EquipmentStatus target) {
        if (savingButton == null && onStatusAction.test(target)) {
            setSaving(button);
        }
    }

    // L-10: until the server answers, every action is locked and the pressed button says "Saving…".
    // So a double click cannot send the same change twice (and lose a race against itself).
    private void setSaving(Button button) {
        savingButton = button;
        refreshButtons();
    }

    private void refreshButtons() {
        if (equipment == null) {
            return;
        }
        EquipmentStatus status = equipment.getStatus();
        QuickAction main = QuickAction.mainFor(status);
        QuickAction second = QuickAction.secondFor(status);
        String locked = QuickAction.lockedReason(status);
        String transferLocked = QuickAction.transferLockedReason(status);

        setUp(mainButton, main, false);
        setUp(secondButton, second, locked != null);
        // Release is in the accent color; Reserve and Back in service are green. The second button is red only for Out of service.
        mainButton.getStyleClass().removeAll(Styles.SUCCESS, Styles.ACCENT);
        mainButton.getStyleClass().add(main == QuickAction.RELEASE ? Styles.ACCENT : Styles.SUCCESS);
        secondButton.getStyleClass().remove(Styles.DANGER);
        if (second == QuickAction.OUT_OF_SERVICE) {
            secondButton.getStyleClass().add(Styles.DANGER);
        }
        lockedHint.setText(locked == null ? "" : locked);
        lockedHint.setVisible(locked != null);

        transferButton.setText(savingButton == transferButton ? SAVING_TEXT : "Move");
        transferButton.setDisable(savingButton != null || transferLocked != null);
        stationField.setDisable(transferLocked != null);
        transferHint.setText(transferLocked == null ? "" : transferLocked);
        transferHint.setVisible(transferLocked != null);
    }

    private void setUp(Button button, QuickAction action, boolean locked) {
        button.setText(button == savingButton ? SAVING_TEXT : action.text());
        ((FontIcon) button.getGraphic()).setIconCode(action.icon());
        button.setDisable(locked || savingButton != null);
    }

    // One fact: a small caption with an icon, and the value in bold under it.
    private static VBox fact(String name, Ikon ikon, Label value) {
        value.getStyleClass().add(Styles.TEXT_BOLD);
        return new VBox(2, UiKit.caption(name, ikon), value);
    }
}
