package client.boundary;

import client.control.LoginController;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/**
 * The login screen: the user types the server IP and port and connects.
 */
public class LoginScreen {

    private final CrisisSyncClientApp app;
    private final LoginController loginController;

    private TextField hostField;
    private TextField portField;
    private Button connectButton;
    private Label messageLabel;

    public LoginScreen(CrisisSyncClientApp app, LoginController loginController) {
        this.app = app;
        this.loginController = loginController;
    }

    /**
     * Builds the login screen.
     */
    public Scene createScene() {
        Label title = new Label("CrisisSync");
        title.setFont(new Font(30));

        Label hostLabel = new Label("Server IP");
        hostField = new TextField();
        hostField.setPromptText("Server IP, e.g. 192.168.1.10");

        Label portLabel = new Label("Port");
        portField = new TextField("5555");

        connectButton = new Button("Connect");
        connectButton.setOnAction(event -> onConnect());

        messageLabel = new Label();

        // Add all components to the login screen.
        VBox root = new VBox(10);
        root.getChildren().addAll(
                title,
                hostLabel,
                hostField,
                portLabel,
                portField,
                connectButton,
                messageLabel
        );

        root.setAlignment(Pos.CENTER);
        root.setMaxWidth(250);

        VBox container = new VBox(root);
        container.setAlignment(Pos.CENTER);

        return new Scene(container, 500, 350);
    }

    /**
     * Checks the IP and port, then connects to the server.
     */
    public void onConnect() {
        messageLabel.setText("");

        // Check the server IP.
        String host = hostField.getText().trim();
        if (host.isEmpty()) {
            showError("Enter server IP");
            return;
        }

        // Check the port number.
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Port must be a number");
            return;
        }

        if (port < 1 || port > 65535) {
            showError("Invalid port range");
            return;
        }

        messageLabel.setTextFill(Color.BLACK);
        messageLabel.setText("Connecting...");
        connectButton.setDisable(true);

        // Connect in a separate thread to avoid freezing the screen.
        new Thread(() -> {
            boolean connected = loginController.connect(host, port);

            Platform.runLater(() -> {
                if (connected) {
                    app.showEquipmentScreen();
                } else {
                    showError("Connection failed");
                    connectButton.setDisable(false);
                }
            });
        }).start();
    }

    /**
     * Shows an error message in red under the Connect button.
     */
    public void showError(String message) {
        messageLabel.setTextFill(Color.RED);
        messageLabel.setText(message);
    }
}
