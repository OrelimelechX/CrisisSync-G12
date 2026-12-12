package client.boundary;

import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import client.control.LoginController;
import client.control.ResourceClientController;
import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.ui.Palette;
import common.ui.ThemeSwitch;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The equipment screen of the logistics officer: a sidebar (the app, the equipment types, the connection),
 * and a page with the status chips and the search, the equipment table, and the details panel with the quick actions.
 * It is built from parts (TypeList, EquipmentTable, DetailsPanel) and the shared kit in common.ui;
 * this class puts them together and runs the conversation with the controller.
 */
public class ResourceManagementScreen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final double SIDEBAR_WIDTH = 250;
    private static final double PAGE_PADDING = 16;
    // The status chips, in order. null = all statuses.
    private static final EquipmentStatus[] STATUS_CHIPS =
            {null, EquipmentStatus.Available, EquipmentStatus.Reserved, EquipmentStatus.OutOfService};

    private final CrisisSyncClientApp app;
    private final LoginController loginController;
    private final ResourceClientController resourceController;

    // Named as in the class diagram.
    private EquipmentTable equipmentTable;
    private TextField stationField;
    // The item chosen in the table, with the version the user sees. Its version is sent with every
    // change, so the server can tell when another client changed it first (Race Condition).
    private Equipment selectedEquipment;

    private TypeList typeList;
    private DetailsPanel details;
    private final ToggleGroup statusChips = new ToggleGroup();
    private final Label pageTitle = new Label();
    private final Label pageSummary = UiKit.caption("");
    private Label liveLabel;
    // The list the table shows now (after the status filter), for the page title's count.
    private List<Equipment> shownEquipment = List.of();
    // After a conflict: the item the change was for, and the server's message, until the fresh list
    // arrives and tells what the item looks like now (FR-RES-07). 0 = no conflict waiting.
    private int conflictItemId;
    private String conflictMessage;
    // What the last change asked for, for the "Saved" message, for example "Item 107 is now Reserved at station 3.".
    private String lastChange;

    public ResourceManagementScreen(CrisisSyncClientApp app,
                                    LoginController loginController,
                                    ResourceClientController resourceController) {
        this.app = app;
        this.loginController = loginController;
        this.resourceController = resourceController;
    }

    /**
     * Builds the equipment screen and connects it to the controller.
     */
    public Scene createScene() {
        equipmentTable = new EquipmentTable();
        typeList = new TypeList();
        details = new DetailsPanel();
        stationField = details.stationField();

        equipmentTable.selectedEquipmentProperty().addListener((obs, oldItem, newItem) -> onSelectEquipment(newItem));
        typeList.setOnTypeChosen(type -> {
            equipmentTable.setTypeFilter(type);
            showPageTitle();
        });
        details.setOnStatusAction(this::onUpdateStatus);
        details.setOnTransfer(this::onTransferEquipment);
        registerControllerCallbacks();

        // The table takes all the room the details panel leaves.
        HBox tableAndDetails = new HBox(UiKit.GAP, equipmentTable, details);
        HBox.setHgrow(equipmentTable, Priority.ALWAYS);
        VBox page = new VBox(UiKit.PADDING, buildPageTop(), tableAndDetails);
        VBox.setVgrow(tableAndDetails, Priority.ALWAYS);
        page.setPadding(new Insets(PAGE_PADDING));
        page.getStyleClass().add(Styles.BG_SUBTLE);
        showPageTitle();

        // A thin line between the sidebar and the page, without the separator's usual side space.
        Separator line = new Separator(Orientation.VERTICAL);
        line.setPadding(Insets.EMPTY);
        HBox left = new HBox(buildSidebar(), line);
        return new Scene(new BorderPane(page, null, null, null, left), 1200, 780);
    }

    // ----- Building the screen -----

    /**
     * The sidebar, from top to bottom: the app name and the connection state, the equipment types,
     * and at the bottom the server address, the light / dark switch and Disconnect.
     */
    private VBox buildSidebar() {
        Label appName = new Label("CrisisSync");
        appName.getStyleClass().addAll(Styles.TITLE_4, Styles.TEXT_BOLD);
        HBox brand = new HBox(UiKit.GAP, UiKit.iconSquare(Feather.PACKAGE, 18, Tone.ACCENT),
                new VBox(appName, UiKit.caption("Equipment")));
        brand.setAlignment(Pos.CENTER_LEFT);

        liveLabel = UiKit.caption("Live updates on", Feather.RADIO);
        liveLabel.setWrapText(true);
        VBox connection = new VBox(UiKit.SMALL_GAP, UiKit.badge("Connected", Tone.SUCCESS, Feather.LINK), liveLabel);
        connection.setAlignment(Pos.CENTER_LEFT);

        VBox types = new VBox(UiKit.SMALL_GAP, UiKit.caption("Equipment types"), typeList);

        // Pushes the footer down to the bottom of the window.
        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        Label server = UiKit.caption("Server " + app.serverAddress(), Feather.SERVER);
        HBox theme = new HBox(UiKit.caption("Theme"), new Spacer(), ThemeSwitch.create());
        theme.setAlignment(Pos.CENTER_LEFT);

        // The opposite of Connect on the login screen: closes the connection and goes back there.
        // Nothing is shut down, so it is a plain button and not the server's power button.
        Button disconnectButton = new Button("Disconnect", UiKit.buttonIcon(Feather.LOG_OUT));
        disconnectButton.setMaxWidth(Double.MAX_VALUE);
        disconnectButton.setOnAction(e -> onDisconnect());

        VBox footer = new VBox(UiKit.GAP, new Separator(), server, theme, disconnectButton);

        VBox sidebar = new VBox(PAGE_PADDING, brand, connection, types, push, footer);
        sidebar.setPadding(new Insets(PAGE_PADDING, UiKit.PADDING, PAGE_PADDING, UiKit.PADDING));
        sidebar.setPrefWidth(SIDEBAR_WIDTH);
        sidebar.setMinWidth(SIDEBAR_WIDTH);
        // The sidebar is the teal part of the palette: inside it the theme's colors are the sidebar's.
        sidebar.getStyleClass().addAll(Palette.SIDEBAR, Styles.BG_DEFAULT);
        return sidebar;
    }

    /**
     * Above the table: the chosen type as the page title with its count ("All equipment, 5 of 8 available"),
     * the status chips (asked from the server: READ with a filter), the search box (local) and Refresh.
     */
    private HBox buildPageTop() {
        pageTitle.getStyleClass().add(Styles.TITLE_3);
        VBox heading = new VBox(2, pageTitle, pageSummary);

        HBox chips = new HBox();
        for (int i = 0; i < STATUS_CHIPS.length; i++) {
            EquipmentStatus status = STATUS_CHIPS[i];
            ToggleButton chip = new ToggleButton(status == null ? "All" : status.displayName());
            chip.setUserData(status);
            chip.setToggleGroup(statusChips);
            // Joined into one segmented control.
            chip.getStyleClass().add(i == 0 ? Styles.LEFT_PILL
                    : i == STATUS_CHIPS.length - 1 ? Styles.RIGHT_PILL : Styles.CENTER_PILL);
            chips.getChildren().add(chip);
        }
        statusChips.selectToggle(statusChips.getToggles().get(0));
        statusChips.selectedToggleProperty().addListener((obs, oldChip, newChip) -> {
            if (newChip == null) {
                // A click on the chosen chip would leave none chosen: keep the old one.
                statusChips.selectToggle(oldChip);
            } else {
                // Ask the server for the list with the new filter (READ with WHERE).
                requestFilteredEquipment();
            }
        });

        CustomTextField search = UiKit.textField("Search by number or type", Feather.SEARCH);
        search.setPrefColumnCount(18);
        search.textProperty().addListener((obs, oldText, text) -> equipmentTable.setSearchText(text));

        // With live updates the list refreshes by itself; this is only for when something seems stuck.
        Button refreshButton = UiKit.iconButton(Feather.REFRESH_CW, "Refresh the list");
        refreshButton.setOnAction(e -> requestFilteredEquipment());

        HBox pageTop = new HBox(UiKit.GAP, heading, new Spacer(), chips, search, refreshButton);
        pageTop.setAlignment(Pos.CENTER_LEFT);
        return pageTop;
    }

    // The page title follows the chosen type, and its count follows the list and the status chip.
    private void showPageTitle() {
        EquipmentType type = typeList.chosenType();
        pageTitle.setText(TypeList.nameOf(type));
        pageSummary.setText(TypeList.summary(shownEquipment, type, statusFilter()));
    }

    /**
     * Tells the controller what this screen does when the server answers.
     * The controller runs these on the OCSF thread, so every screen change goes through Platform.runLater.
     */
    private void registerControllerCallbacks() {
        resourceController.setOnEquipmentList(equipmentList ->
                Platform.runLater(() -> displayEquipment(equipmentList)));
        resourceController.setOnUpdateSuccess(() ->
                Platform.runLater(this::showUpdateSuccess));
        resourceController.setOnConflict(message ->
                Platform.runLater(() -> onConflict(message)));
        resourceController.setOnError(message ->
                Platform.runLater(() -> showError(message)));
        resourceController.setOnLiveUpdate(changedIds ->
                Platform.runLater(() -> showLiveUpdate(changedIds)));
    }

    // ----- User actions -----

    // A new item was chosen, or the same item arrived again with new data after a refresh.
    private void onSelectEquipment(Equipment equipment) {
        selectedEquipment = equipment;
        details.show(equipment);
    }

    /**
     * A quick action: sends the new status and the version the user sees.
     * When a station is typed in stationField, the item also moves there (for example: reserve for station 2).
     * When the field is empty, the item keeps its current station.
     * Returns true when the request was sent (the panel then waits for the answer).
     */
    public boolean onUpdateStatus(EquipmentStatus newStatus) {
        if (selectedEquipment == null) {
            return false;
        }
        int stationId = selectedEquipment.getCurrentStationId();
        // A locked field (a reserved item) does not count, even if a number is still written in it.
        String typed = stationField.isDisabled() ? "" : stationField.getText().trim();
        if (!typed.isEmpty()) {
            stationId = parseStation(typed);
            if (stationId <= 0) {
                details.showMessage(Tone.WARNING, "Check the station", "The station must be a whole number above 0.");
                return false;
            }
        }
        return sendChange(newStatus, stationId);
    }

    // The typed station as a number, or 0 when it is not a whole number.
    private static int parseStation(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Moves the item to the station typed in stationField. The status stays as it is.
     * Returns true when the request was sent.
     */
    public boolean onTransferEquipment() {
        if (selectedEquipment == null) {
            return false;
        }
        // A station is any whole number above 0 (there is no stations table), as the server checks.
        int stationId = parseStation(stationField.getText());
        if (stationId <= 0) {
            details.showMessage(Tone.WARNING, "Check the station", "The station must be a whole number above 0.");
            return false;
        }
        if (stationId == selectedEquipment.getCurrentStationId()) {
            details.showMessage(Tone.WARNING, "Already there",
                    "Item " + selectedEquipment.getResourceId() + " is already at station " + stationId + ".");
            return false;
        }
        return sendChange(selectedEquipment.getStatus(), stationId);
    }

    // Both actions send the same request, so the server and the protocol stay as they are.
    private boolean sendChange(EquipmentStatus status, int stationId) {
        details.clearMessage();
        lastChange = "Item " + selectedEquipment.getResourceId() + " is now" + statusAt(status, stationId);
        resourceController.updateEquipmentStatus(selectedEquipment.getResourceId(), status, stationId,
                selectedEquipment.getVersion());
        return true;
    }

    // " reserved at station 5.": how the "Saved" and the conflict messages tell where an item is now.
    private static String statusAt(EquipmentStatus status, int stationId) {
        return " " + status.displayName().toLowerCase() + " at station " + stationId + ".";
    }

    // Asks for the list with the chosen status chip. The controller remembers it for every later refresh.
    private void requestFilteredEquipment() {
        resourceController.requestEquipmentList(statusFilter());
    }

    // The status of the chosen chip, or null for "All".
    private EquipmentStatus statusFilter() {
        return (EquipmentStatus) statusChips.getSelectedToggle().getUserData();
    }

    /**
     * Disconnects through the controller and returns to the login screen.
     */
    private void onDisconnect() {
        loginController.logout();
        app.showLoginScreen();
    }

    // ----- Answers from the server (on the JavaFX thread) -----

    /**
     * Shows the equipment list from the server. The chosen item stays chosen, now with its new version.
     * The list should already match the status chip (the server filters); filtering here again is a safety net.
     */
    public void displayEquipment(List<Equipment> equipmentList) {
        EquipmentStatus filter = statusFilter();
        List<Equipment> shown = equipmentList.stream()
                .filter(e -> filter == null || e.getStatus() == filter)
                .toList();
        shownEquipment = shown;
        equipmentTable.setEquipment(shown);
        typeList.update(shown, filter);
        showPageTitle();

        if (conflictItemId != 0) {
            showConflictAlert(conflictDetails(equipmentList));
            conflictItemId = 0;
        }
    }

    private void showUpdateSuccess() {
        details.setIdle();
        // The typed station belonged to this change. A later action must not move the item there again.
        stationField.clear();
        details.showMessage(Tone.SUCCESS, "Saved", lastChange);
    }

    // Another client changed the item first. The controller already asked for the fresh list;
    // when it arrives, displayEquipment tells what the item looks like now.
    private void onConflict(String message) {
        details.setIdle();
        // The typed station belonged to the change that was not saved.
        stationField.clear();
        conflictItemId = selectedEquipment == null ? 0 : selectedEquipment.getResourceId();
        conflictMessage = message;
        if (conflictItemId == 0) {
            showConflictAlert("Your change was not saved. " + message);
        }
    }

    // FR-RES-07: which item, and what it is now. For example "Your change was not saved.
    // Item 107 was just changed by another station. It is now Reserved at station 5."
    private String conflictDetails(List<Equipment> freshList) {
        String now = freshList.stream()
                .filter(e -> e.getResourceId() == conflictItemId)
                .findFirst()
                .map(e -> " It is now" + statusAt(e.getStatus(), e.getCurrentStationId()))
                .orElse(" It no longer matches the status filter.");
        return "Your change was not saved. " + conflictMessage + now;
    }

    /**
     * Shows that another client changed the item first (Race Condition), inside the details panel,
     * without a window that blocks the screen.
     */
    public void showConflictAlert(String message) {
        details.showMessage(Tone.DANGER, "Changed by another client", message);
    }

    // An error while a change was being saved is the answer to it (for example a change the rules
    // do not allow): shown in the panel. Any other error (the list could not be read) is a real
    // problem and gets a window.
    private void showError(String message) {
        if (details.isSaving()) {
            details.setIdle();
            details.showMessage(Tone.WARNING, "Not saved", message);
            return;
        }
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Operation failed");
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Another client changed items: show when, and make their rows blink when the new list arrives.
    private void showLiveUpdate(List<Integer> changedIds) {
        liveLabel.setText("Live updates on · last change " + LocalTime.now().format(CLOCK)
                + " (item " + String.join(", ", changedIds.stream().map(String::valueOf).toList()) + ")");
        equipmentTable.flash(changedIds);
    }
}
