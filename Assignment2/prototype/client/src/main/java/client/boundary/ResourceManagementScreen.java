package client.boundary;

import client.control.LoginController;
import client.control.ResourceClientController;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The equipment screen: shows the equipment table, updates status and station,
 * filters by status, and shows success, conflict and error messages.
 */
public class ResourceManagementScreen {

    private final CrisisSyncClientApp app;
    private final LoginController loginController;
    private final ResourceClientController resourceController;

    private TableView<Equipment> equipmentTable;
    private ComboBox<EquipmentStatus> statusBox;
    private TextField stationField;
    private ComboBox<String> filterBox;
    private Label statusLabel;
    private Label selectedEquipmentLabel;

    // Save the equipment selected by the user.
    // Its version is the one the user saw, and it is sent with the update (Race Condition check).
    private Equipment selectedEquipment;

    // Check if the table is being refreshed.
    private boolean refreshingTable = false;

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
        Label title = new Label("Equipment Management");
        title.setFont(new Font(30));

        statusLabel = new Label("Connected to server");
        statusLabel.setTextFill(Color.GREEN);

        // Create the status filter.
        Label filterLabel = new Label("Filter by status");
        filterBox = new ComboBox<>();
        filterBox.getItems().addAll(
                "All",
                "Available",
                "Reserved",
                "OutOfService"
        );
        filterBox.setValue("All");
        filterBox.setOnAction(event -> onFilterChanged());

        // Refresh the table using the current filter.
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> requestFilteredEquipment());

        // Disconnect and return to the login screen.
        Button disconnectButton = new Button("Disconnect");
        disconnectButton.setOnAction(event -> onDisconnect());

        buildEquipmentTable();

        // Create the fields for updating equipment.
        selectedEquipmentLabel = new Label("Selected equipment: None");

        Label newStatusLabel = new Label("New Status");
        statusBox = new ComboBox<>();
        statusBox.getItems().addAll(EquipmentStatus.values());
        statusBox.setPromptText("Select status");

        Label stationLabel = new Label("Station ID");
        stationField = new TextField();
        stationField.setPromptText("Enter station ID");
        stationField.setMaxWidth(150);

        Button updateButton = new Button("Update");
        updateButton.setOnAction(event -> onUpdateStatus());

        // Listen for changes in the selected row.
        equipmentTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldEquipment, newEquipment) -> onSelectEquipment(newEquipment));

        registerControllerCallbacks();

        // Add all components to the equipment screen.
        VBox root = new VBox(10);
        root.getChildren().addAll(
                title,
                statusLabel,
                filterLabel,
                filterBox,
                refreshButton,
                disconnectButton,
                equipmentTable,
                selectedEquipmentLabel,
                newStatusLabel,
                statusBox,
                stationLabel,
                stationField,
                updateButton
        );

        root.setAlignment(Pos.CENTER);

        // Add space below the Update button.
        VBox.setMargin(updateButton, new Insets(0, 0, 20, 0));

        return new Scene(root, 900, 600);
    }

    /**
     * Creates the equipment table with its 7 columns.
     */
    private void buildEquipmentTable() {
        equipmentTable = new TableView<>();

        // ID column.
        TableColumn<Equipment, Integer> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            int id = equipment.getResourceId();
            return new ReadOnlyObjectWrapper<>(id);
        });
        equipmentTable.getColumns().add(idColumn);

        // Type column.
        TableColumn<Equipment, EquipmentType> typeColumn =
                new TableColumn<>("Type");

        typeColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            EquipmentType type = equipment.getEquipmentType();
            return new ReadOnlyObjectWrapper<>(type);
        });
        equipmentTable.getColumns().add(typeColumn);

        // Status column.
        TableColumn<Equipment, EquipmentStatus> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            EquipmentStatus status = equipment.getStatus();
            return new ReadOnlyObjectWrapper<>(status);
        });
        equipmentTable.getColumns().add(statusColumn);

        // Station column.
        TableColumn<Equipment, Integer> stationColumn =
                new TableColumn<>("Station");

        stationColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            int stationId = equipment.getCurrentStationId();
            return new ReadOnlyObjectWrapper<>(stationId);
        });
        equipmentTable.getColumns().add(stationColumn);

        // Engine hours column.
        TableColumn<Equipment, Integer> engineHoursColumn =
                new TableColumn<>("Engine hours");

        engineHoursColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            int engineHours = equipment.getEngineHours();
            return new ReadOnlyObjectWrapper<>(engineHours);
        });
        equipmentTable.getColumns().add(engineHoursColumn);

        // Last update column.
        TableColumn<Equipment, LocalDateTime> lastUpdateColumn =
                new TableColumn<>("Last update");

        lastUpdateColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            LocalDateTime lastUpdate = equipment.getLastStatusUpdate();
            return new ReadOnlyObjectWrapper<>(lastUpdate);
        });
        equipmentTable.getColumns().add(lastUpdateColumn);

        // Version column.
        TableColumn<Equipment, Integer> versionColumn =
                new TableColumn<>("Version");

        versionColumn.setCellValueFactory(rowData -> {
            Equipment equipment = rowData.getValue();
            int version = equipment.getVersion();
            return new ReadOnlyObjectWrapper<>(version);
        });
        equipmentTable.getColumns().add(versionColumn);

        // Set column widths.
        idColumn.setPrefWidth(50);
        typeColumn.setPrefWidth(180);
        statusColumn.setPrefWidth(110);
        stationColumn.setPrefWidth(70);
        engineHoursColumn.setPrefWidth(110);
        lastUpdateColumn.setPrefWidth(240);
        versionColumn.setPrefWidth(80);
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

        resourceController.setOnConflict(conflictMessage ->
                Platform.runLater(() -> showConflictAlert(conflictMessage)));

        resourceController.setOnError(errorMessage ->
                Platform.runLater(() -> showError(errorMessage)));
    }

    /**
     * Saves the row the user selected, with the version the user sees now.
     */
    private void onSelectEquipment(Equipment newEquipment) {
        // During a refresh we keep the old selected version.
        if (refreshingTable || newEquipment == null) {
            return;
        }

        selectedEquipment = newEquipment;
        statusBox.setValue(selectedEquipment.getStatus());
        stationField.setText(String.valueOf(selectedEquipment.getCurrentStationId()));
        selectedEquipmentLabel.setText("Selected equipment: " + selectedEquipment.getResourceId());
    }

    /**
     * Checks the fields and sends the update with the version the user saw when selecting the row.
     */
    public void onUpdateStatus() {
        // Check if the user selected equipment.
        if (selectedEquipment == null) {
            showStatusMessage("Select equipment first");
            return;
        }

        // Check if the user selected a status.
        EquipmentStatus newStatus = statusBox.getValue();
        if (newStatus == null) {
            showStatusMessage("Select a status");
            return;
        }

        // Check the station ID.
        int stationId;
        try {
            stationId = Integer.parseInt(stationField.getText().trim());
        } catch (NumberFormatException e) {
            showStatusMessage("Invalid station ID");
            return;
        }

        if (stationId <= 0) {
            showStatusMessage("Invalid station ID");
            return;
        }

        // Send the update request with the selected version.
        resourceController.updateEquipmentStatus(
                selectedEquipment.getResourceId(),
                newStatus,
                stationId,
                selectedEquipment.getVersion()
        );
    }

    /**
     * Clears the selection and asks the server for the list with the new filter.
     */
    private void onFilterChanged() {
        clearSelectedEquipment();
        requestFilteredEquipment();
    }

    /**
     * Requests equipment based on the selected filter.
     */
    private void requestFilteredEquipment() {
        String selectedFilter = filterBox.getValue();

        if ("All".equals(selectedFilter)) {
            resourceController.requestEquipmentList();
        } else {
            EquipmentStatus filterStatus = EquipmentStatus.valueOf(selectedFilter);
            resourceController.requestEquipmentList(filterStatus);
        }
    }

    /**
     * Disconnects through the controller and returns to the login screen.
     */
    private void onDisconnect() {
        loginController.logout();
        app.showLoginScreen();
    }

    /**
     * Shows the equipment list from the server.
     * A live update brings all items, so the current filter is applied here too.
     */
    public void displayEquipment(List<Equipment> equipmentList) {
        // Keep the old selected version during the refresh.
        refreshingTable = true;

        try {
            equipmentTable.getSelectionModel().clearSelection();
            String selectedFilter = filterBox.getValue();

            if ("All".equals(selectedFilter)) {
                equipmentTable.getItems().setAll(equipmentList);
            } else {
                EquipmentStatus filterStatus = EquipmentStatus.valueOf(selectedFilter);
                equipmentTable.getItems().clear();

                // Add only equipment that matches the filter.
                for (Equipment equipment : equipmentList) {
                    if (equipment.getStatus() == filterStatus) {
                        equipmentTable.getItems().add(equipment);
                    }
                }
            }
        } finally {
            refreshingTable = false;
        }
    }

    /**
     * Shows a success message and clears the fields.
     */
    private void showUpdateSuccess() {
        statusLabel.setTextFill(Color.GREEN);
        statusLabel.setText("Equipment updated successfully");
        clearSelectedEquipment();
    }

    /**
     * Shows a warning when another client changed the equipment first (Race Condition).
     */
    public void showConflictAlert(String message) {
        showStatusMessage(message);

        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Conflict");
        alert.setHeaderText("Equipment was modified by another client");
        alert.setContentText(message);
        alert.showAndWait();

        clearSelectedEquipment();
    }

    /**
     * Shows an error message.
     */
    private void showError(String message) {
        showStatusMessage(message);

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Operation failed");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Shows a red message under the title.
     */
    private void showStatusMessage(String message) {
        statusLabel.setTextFill(Color.RED);
        statusLabel.setText(message);
    }

    /**
     * Forgets the selected equipment and clears the update fields.
     */
    private void clearSelectedEquipment() {
        selectedEquipment = null;
        selectedEquipmentLabel.setText("Selected equipment: None");
        equipmentTable.getSelectionModel().clearSelection();
        statusBox.setValue(null);
        stationField.clear();
    }
}
