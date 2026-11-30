package server.boundary;

import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import server.control.CrisisSyncServer;
import server.control.ResourceController;
import server.control.ServerEvents;

import java.io.IOException;
import java.util.function.Function;
import java.util.function.Predicate;

import static server.control.LogTags.BLOCKED;
import static server.control.LogTags.CONNECTED;
import static server.control.LogTags.DISCONNECTED;
import static server.control.LogTags.ERROR;
import static server.control.LogTags.FAILED;
import static server.control.LogTags.HOLD;
import static server.control.LogTags.LOCK;
import static server.control.LogTags.WON;

/**
 * The server's monitor window: starts and stops the server, shows the connected clients
 * (IP, host name, status) and a live log of every request, who won the lock and who was blocked.
 */
public class ServerMonitorScreen extends Application implements ServerEvents {
    // Colors of the table and the log, in one place.
    private static final String GREEN = "#0c8f7a";
    private static final String RED = "#c92a2a";
    private static final String ORANGE = "#d9480f";
    private static final String BLUE = "#1b6ec2";
    private static final String GRAY = "#868e96";

    // MySQL address. connectTimeout: a wrong host fails after 3 seconds instead of freezing the window.
    private static final String DB_URL_FORMAT = "jdbc:mysql://%s:3306/crisissync_proto?connectTimeout=3000";

    // Fields named as in the class diagram.
    private TextField portField;
    private TableView<ClientRow> clientTable;
    private ListView<String> logView;

    private TextField hostField;
    private TextField userField;
    private PasswordField passwordField;
    private TextField lockHoldField;
    private Button startButton;
    private Button stopButton;

    // Created when Start is pressed, null while the server is stopped.
    private CrisisSyncServer server;
    private ResourceController controller;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setTop(buildTopBar());
        root.setCenter(buildClientTable());
        root.setRight(buildLogView());
        root.setPadding(new Insets(10));

        stage.setScene(new Scene(root, 1100, 600));
        stage.setTitle("CrisisSync Server Monitor");
        // Closing the window also stops the server, otherwise its threads keep the program running.
        stage.setOnCloseRequest(e -> onStopServer());
        stage.show();
    }

    // ----- Building the window -----

    // The two rows at the top: connection fields, then lock hold and the buttons.
    private VBox buildTopBar() {
        portField = new TextField("5555");
        hostField = new TextField("localhost");
        userField = new TextField("root");
        passwordField = new PasswordField();
        lockHoldField = new TextField("0");
        startButton = new Button("Start Server");
        stopButton = new Button("Stop Server");
        stopButton.setDisable(true);
        portField.setPrefColumnCount(5);
        lockHoldField.setPrefColumnCount(5);

        // What happens when each button is pressed.
        startButton.setOnAction(e -> onStartServer());
        stopButton.setOnAction(e -> onStopServer());
        // Every change in the field reaches the controller at once, also while the server runs.
        lockHoldField.textProperty().addListener((obs, oldText, newText) -> applyLockHold());

        HBox connectionRow = new HBox(8,
                new Label("Port"), portField,
                new Label("MySQL host"), hostField,
                new Label("User"), userField,
                new Label("Password"), passwordField);
        HBox controlRow = new HBox(8,
                new Label("Lock hold (ms)"), lockHoldField,
                startButton, stopButton);
        connectionRow.setAlignment(Pos.CENTER_LEFT);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        VBox top = new VBox(8, connectionRow, controlRow);
        top.setPadding(new Insets(0, 0, 10, 0));
        return top;
    }

    // The clients table: one row per client, the status in green or red.
    private TableView<ClientRow> buildClientTable() {
        clientTable = new TableView<>();
        TableColumn<ClientRow, String> idColumn = new TableColumn<>("ID");
        TableColumn<ClientRow, String> ipColumn = new TableColumn<>("IP");
        TableColumn<ClientRow, String> hostColumn = new TableColumn<>("Host Name");
        TableColumn<ClientRow, String> statusColumn = new TableColumn<>("Status");

        // Where each column takes its text from: a field of the row's ClientRow.
        idColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        ipColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().ip()));
        hostColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().hostName()));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        idColumn.setMaxWidth(60);

        // Status text in green or red, so a disconnect is seen at once.
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                showColored(this, status, empty, ServerMonitorScreen::statusStyle);
            }
        });

        clientTable.getColumns().addAll(idColumn, ipColumn, hostColumn, statusColumn);
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return clientTable;
    }

    // The concurrency and audit log: one line per event, colored by its first word.
    private ListView<String> buildLogView() {
        logView = new ListView<>();
        logView.setPrefWidth(520);
        logView.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 12px;");
        logView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                showColored(this, line, empty, ServerMonitorScreen::logStyle);
            }
        });
        return logView;
    }

    // ----- Buttons -----

    // Start Server: reads the fields, checks MySQL, then starts listening.
    public void onStartServer() {
        Integer port = parseIntOrNull(portField);
        if (port == null) {
            showError("Port must be a number, for example 5555.");
            return;
        }
        String dbUrl = String.format(DB_URL_FORMAT, hostField.getText().trim());

        server = new CrisisSyncServer(port);
        server.setEvents(this);
        controller = new ResourceController(server, dbUrl, userField.getText().trim(), passwordField.getText());
        server.setController(controller);
        // A new controller on every Start: give it the value that is already in the field.
        applyLockHold();

        // Before listening: make sure MySQL answers, so clients never meet a server without a database.
        Response check = controller.getEquipmentList(new Request(MessageType.GetEquipment), null);
        if (!check.isSuccess()) {
            startFailed("Cannot connect to MySQL: " + check.getErrorMessage());
            return;
        }

        try {
            server.listen();
        } catch (IOException e) {
            startFailed("Cannot listen on port " + port + ". Is another server running? " + e.getMessage());
            return;
        }
        setRunning(true);
    }

    // Stop Server: disconnects every client and stops listening.
    public void onStopServer() {
        if (server == null) {
            return;
        }
        try {
            server.close();
        } catch (IOException e) {
            appendLog("Error while stopping: " + e.getMessage());
        }
        server = null;
        setRunning(false);
    }

    // Start did not work: forget the half-built server and tell the user why.
    private void startFailed(String message) {
        server = null;
        controller = null;
        showError(message);
    }

    // ----- ServerEvents: called by the server, usually on a client's thread -----

    @Override
    public void log(String line) {
        Platform.runLater(() -> appendLog(line));
    }

    @Override
    public void clientConnected(int clientId, String ip, String hostName) {
        Platform.runLater(() -> showClientConnected(clientId, ip, hostName));
    }

    @Override
    public void clientDisconnected(int clientId) {
        Platform.runLater(() -> showClientDisconnected(clientId));
    }

    // ----- Screen updates: run only on the JavaFX thread -----

    // Adds one line at the bottom of the log and scrolls to it.
    public void appendLog(String line) {
        logView.getItems().add(line);
        logView.scrollTo(logView.getItems().size() - 1);
    }

    // A client connected. If the same computer has a DISCONNECTED row, reuse it; otherwise add a row.
    public void showClientConnected(int clientId, String ip, String hostName) {
        ClientRow row = new ClientRow(clientId, ip, hostName, ClientRow.CONNECTED);
        int index = indexOfRow(old -> old.ip().equals(ip) && old.status().equals(ClientRow.DISCONNECTED));
        if (index >= 0) {
            clientTable.getItems().set(index, row);
        } else {
            clientTable.getItems().add(row);
        }
    }

    // A client left: its row stays, in red.
    public void showClientDisconnected(int clientId) {
        int index = indexOfRow(row -> row.id() == clientId);
        if (index >= 0) {
            ClientRow row = clientTable.getItems().get(index);
            clientTable.getItems().set(index, row.withStatus(ClientRow.DISCONNECTED));
        }
    }

    // The position of the first row that matches, or -1 when there is none.
    private int indexOfRow(Predicate<ClientRow> matches) {
        var rows = clientTable.getItems();
        for (int i = 0; i < rows.size(); i++) {
            if (matches.test(rows.get(i))) {
                return i;
            }
        }
        return -1;
    }

    // While the server runs: Start and the fields are locked, Stop is available. And the other way round.
    private void setRunning(boolean running) {
        startButton.setDisable(running);
        stopButton.setDisable(!running);
        portField.setDisable(running);
        hostField.setDisable(running);
        userField.setDisable(running);
        passwordField.setDisable(running);
    }

    // Passes the "Lock hold (ms)" field to the controller. Text that is not a number counts as 0.
    private void applyLockHold() {
        if (controller == null) {
            return;
        }
        Integer millis = parseIntOrNull(lockHoldField);
        controller.setLockHoldMillis(millis == null ? 0 : millis);
    }

    // ----- Small helpers -----

    // The number typed in a field, or null when it is not a number.
    private static Integer parseIntOrNull(TextField field) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Shared by the table cells and the log cells: show the text in the style chosen for it.
    private static void showColored(Cell<String> cell, String text, boolean empty, Function<String, String> styleOf) {
        if (empty || text == null) {
            cell.setText(null);
            cell.setStyle("");
            return;
        }
        cell.setText(text);
        cell.setStyle(styleOf.apply(text));
    }

    // Green for CONNECTED, red for DISCONNECTED.
    private static String statusStyle(String status) {
        return textStyle(ClientRow.CONNECTED.equals(status) ? GREEN : RED, true);
    }

    // The color of one log line, by its first word: green for the winner, red for the blocked.
    private static String logStyle(String line) {
        if (hasTag(line, WON)) {
            return textStyle(GREEN, true);
        }
        if (hasTag(line, BLOCKED)) {
            return textStyle(RED, true);
        }
        if (line.contains(FAILED) || hasTag(line, ERROR)) {
            return textStyle(RED, false);
        }
        if (hasTag(line, LOCK) || hasTag(line, HOLD)) {
            return textStyle(ORANGE, false);
        }
        if (hasTag(line, DISCONNECTED)) {
            return textStyle(GRAY, false);
        }
        if (hasTag(line, CONNECTED)) {
            return textStyle(BLUE, false);
        }
        return "";
    }

    // True when the word appears as a separate word, so CONNECTED is not found inside DISCONNECTED.
    private static boolean hasTag(String line, String tag) {
        return line.contains(" " + tag + " ");
    }

    // JavaFX CSS for a text color, bold or not.
    private static String textStyle(String color, boolean bold) {
        return "-fx-text-fill: " + color + ";" + (bold ? " -fx-font-weight: bold;" : "");
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
