package server.boundary;

import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import javafx.application.Application;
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
    private TableView<Object> clientTable;   // the row type comes in step 6.5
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
        TableColumn<Object, String> idColumn = new TableColumn<>("ID");
        TableColumn<Object, String> ipColumn = new TableColumn<>("IP");
        TableColumn<Object, String> hostColumn = new TableColumn<>("Host Name");
        TableColumn<Object, String> statusColumn = new TableColumn<>("Status");
        clientTable.getColumns().addAll(idColumn, ipColumn, hostColumn, statusColumn);
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        logView = new ListView<>();
        logView.setPrefWidth(520);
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
        // Step 6.5: add or update the client's row in the table.
    }

    @Override
    public void clientDisconnected(int clientId) {
        // Step 6.5: mark the client's row as DISCONNECTED.
    }

    // ----- Screen updates: run only on the JavaFX thread -----

    // Adds one line at the bottom of the log and scrolls to it.
    public void appendLog(String line) {
        logView.getItems().add(line);
        logView.scrollTo(logView.getItems().size() - 1);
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