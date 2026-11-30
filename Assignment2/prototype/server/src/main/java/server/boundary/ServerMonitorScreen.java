package server.boundary;

import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import server.control.CrisisSyncServer;
import server.control.ResourceController;
import server.control.ServerEvents;

import java.io.IOException;


/**
 * The server's monitor window: starts and stops the server, shows the connected clients
 * (IP, host name, status) and a live log of every request, who won the lock and who was blocked.
 */
public class ServerMonitorScreen extends Application implements ServerEvents {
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
        portField = new TextField("5555");
        hostField = new TextField("localhost");
        userField = new TextField("root");
        passwordField = new PasswordField();
        lockHoldField = new TextField("0");
        startButton = new Button("Start Server");
        stopButton = new Button("Stop Server");
        stopButton.setDisable(true);
        // What happens when each button is pressed.
        startButton.setOnAction(e -> onStartServer());
        stopButton.setOnAction(e -> onStopServer());

        HBox connectionRow = new HBox(8,
                new Label("Port"), portField,
                new Label("MySQL host"), hostField,
                new Label("User"), userField,
                new Label("Password"), passwordField);

        HBox controlRow = new HBox(8,
                new Label("Lock hold (ms)"), lockHoldField,
                startButton, stopButton);

        VBox top = new VBox(8, connectionRow, controlRow);
        top.setPadding(new Insets(0, 0, 10, 0));
        portField.setPrefColumnCount(5);
        lockHoldField.setPrefColumnCount(5);
        connectionRow.setAlignment(Pos.CENTER_LEFT);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        clientTable = new TableView<>();
        TableColumn<ClientRow, String> idColumn = new TableColumn<>("ID");
        TableColumn<ClientRow, String> ipColumn = new TableColumn<>("IP");
        TableColumn<ClientRow, String> hostColumn = new TableColumn<>("Host Name");
        TableColumn<ClientRow, String> statusColumn = new TableColumn<>("Status");
        // Where each column takes its text from: a field of the row's ClientRow.
        idColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        idColumn.setMaxWidth(60);
        ipColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().ip()));
        hostColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().hostName()));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        // Status text in green or red, so a disconnect is seen at once.
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(status);
                String color = ClientRow.CONNECTED.equals(status) ? "#0c8f7a" : "#c92a2a";
                setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
        clientTable.getColumns().addAll(idColumn, ipColumn, hostColumn, statusColumn);
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        logView = new ListView<>();
        logView.setPrefWidth(520);
        // Each log line is drawn in the color chosen by logStyle().
        logView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                if (empty || line == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(line);
                setStyle(logStyle(line));
            }
        });
        logView.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 12px;");
        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(clientTable);
        root.setRight(logView);
        root.setPadding(new Insets(10));
        stage.setScene(new Scene(root, 1100, 600));

        stage.setTitle("CrisisSync Server Monitor");
        // Closing the window also stops the server, otherwise its threads keep the program running.
        stage.setOnCloseRequest(e -> onStopServer());
        stage.show();
    }

    // Start Server: reads the fields, checks MySQL, then starts listening.
    public void onStartServer() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Port must be a number, for example 5555.");
            return;
        }
        String dbUrl = "jdbc:mysql://" + hostField.getText().trim() + ":3306/crisissync_proto";

        server = new CrisisSyncServer(port);
        server.setEvents(this);
        controller = new ResourceController(server, dbUrl, userField.getText().trim(), passwordField.getText());
        server.setController(controller);

        // Before listening: make sure MySQL answers, so clients never meet a server without a database.
        Response check = controller.getEquipmentList(new Request(MessageType.GetEquipment), null);
        if (!check.isSuccess()) {
            showError("Cannot connect to MySQL: " + check.getErrorMessage());
            server = null;
            return;
        }

        try {
            server.listen();
        } catch (IOException e) {
            showError("Cannot listen on port " + port + ". Is another server running? " + e.getMessage());
            server = null;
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

    // The color of one log line, by the word after the time: green for the winner, red for the blocked.
    private static String logStyle(String line) {
        if (line.contains(" WON ")) {
            return "-fx-text-fill: #0c8f7a; -fx-font-weight: bold;";
        }
        if (line.contains(" BLOCKED ")) {
            return "-fx-text-fill: #c92a2a; -fx-font-weight: bold;";
        }
        if (line.contains("FAILED") || line.contains(" ERROR ")) {
            return "-fx-text-fill: #c92a2a;";
        }
        if (line.contains(" LOCK ") || line.contains(" HOLD ")) {
            return "-fx-text-fill: #d9480f;";
        }
        if (line.contains(" DISCONNECTED ")) {
            return "-fx-text-fill: #868e96;";
        }
        if (line.contains(" CONNECTED ")) {
            return "-fx-text-fill: #1b6ec2;";
        }
        return "";
    }

    // A client connected. If the same computer has a DISCONNECTED row, reuse it; otherwise add a row.
    public void showClientConnected(int clientId, String ip, String hostName) {
        ClientRow row = new ClientRow(clientId, ip, hostName, ClientRow.CONNECTED);
        var rows = clientTable.getItems();
        for (int i = 0; i < rows.size(); i++) {
            ClientRow old = rows.get(i);
            if (old.ip().equals(ip) && old.status().equals(ClientRow.DISCONNECTED)) {
                rows.set(i, row);
                return;
            }
        }
        rows.add(row);
    }

    // A client left: its row stays, in red.
    public void showClientDisconnected(int clientId) {
        var rows = clientTable.getItems();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).id() == clientId) {
                rows.set(i, rows.get(i).withStatus(ClientRow.DISCONNECTED));
                return;
            }
        }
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

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}