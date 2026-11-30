package server.boundary;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

/**
 * The server's monitor window: starts and stops the server, shows the connected clients
 * (IP, host name, status) and a live log of every request, who won the lock and who was blocked.
 */
public class ServerMonitorScreen extends Application {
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
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}