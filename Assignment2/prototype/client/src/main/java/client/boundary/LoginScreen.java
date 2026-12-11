package client.boundary;

import atlantafx.base.controls.Card;
import atlantafx.base.theme.Styles;
import client.control.LoginController;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

/**
 * The login screen: the user types the server IP and port and connects.
 */
public class LoginScreen {
    private static final double CARD_WIDTH = 380;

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
     * Builds the login screen: one card in the middle of the window.
     */
    public Scene createScene() {
        hostField = UiKit.textField("Server IP, e.g. 192.168.1.10", Feather.SERVER);
        portField = UiKit.textField("Port", Feather.HASH);
        portField.setText("5555");
        portField.setPrefColumnCount(5);

        connectButton = new Button("Connect", UiKit.buttonIcon(Feather.LOG_IN));
        connectButton.getStyleClass().add(Styles.ACCENT);
        connectButton.setMaxWidth(Double.MAX_VALUE);
        // Enter in any field presses Connect.
        connectButton.setDefaultButton(true);
        connectButton.setOnAction(event -> onConnect());

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        VBox hostBox = UiKit.field("Server IP", hostField);
        HBox fields = new HBox(UiKit.GAP, hostBox, UiKit.field("Port", portField));
        HBox.setHgrow(hostBox, Priority.ALWAYS);

        Card card = UiKit.card(
                new VBox(4, UiKit.appTitle("CrisisSync", Feather.PACKAGE),
                        UiKit.caption("Equipment management · connect to the server")),
                new VBox(UiKit.GAP, fields, connectButton, messageLabel));
        card.setMaxWidth(CARD_WIDTH);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane root = new StackPane(card);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add(Styles.BG_SUBTLE);
        return new Scene(root, 560, 400);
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

        Tone.clear(messageLabel);
        messageLabel.getStyleClass().add(Styles.TEXT_MUTED);
        messageLabel.setText("Connecting...");
        connectButton.setDisable(true);

        // Connect in a separate thread to avoid freezing the screen.
        new Thread(() -> {
            boolean connected = loginController.connect(host, port);

            Platform.runLater(() -> {
                if (connected) {
                    app.showEquipmentScreen();
                } else {
                    showError("Connection failed. Check the IP and port, and that the server is running.");
                    connectButton.setDisable(false);
                }
            });
        }).start();
    }

    /**
     * Shows an error message in red under the Connect button.
     */
    public void showError(String message) {
        messageLabel.getStyleClass().remove(Styles.TEXT_MUTED);
        Tone.DANGER.paintText(messageLabel);
        messageLabel.setText(message);
    }
}
