package client.boundary;

import client.control.CrisisSyncClient;
import client.control.LoginController;
import client.control.ResourceClientController;
import common.ui.ThemeSwitch;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * The main client application of CrisisSync.
 * Creates the connection and the controllers, and moves between the two screens.
 */
public class CrisisSyncClientApp extends Application {

    // Create the client and its controllers.
    private final CrisisSyncClient client =
            new CrisisSyncClient("", 5555);
    private final LoginController loginController =
            new LoginController(client);
    private final ResourceClientController resourceController =
            new ResourceClientController(client);

    // The one window of the application. Each screen puts its scene in it.
    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        // The look of every screen and dialog (AtlantaFX). The program always opens light.
        ThemeSwitch.apply(false);

        // Register the controller once, so after a reconnect no message is handled twice.
        client.registerController(resourceController);
        showLoginScreen();
    }

    /**
     * Shows the login screen.
     */
    public void showLoginScreen() {
        LoginScreen loginScreen = new LoginScreen(this, loginController);

        primaryStage.setTitle("CrisisSync - Login");
        primaryStage.setScene(loginScreen.createScene());
        primaryStage.show();
    }

    /**
     * Shows the equipment management screen.
     */
    public void showEquipmentScreen() {
        ResourceManagementScreen equipmentScreen =
                new ResourceManagementScreen(this, loginController, resourceController);
        Scene scene = equipmentScreen.createScene();

        primaryStage.setTitle("CrisisSync - Equipment");
        primaryStage.setScene(scene);

        // Handle a lost connection to the server.
        client.setOnConnectionLost(() -> {
            Platform.runLater(() -> {

                // Check if we already left the equipment screen (for example, after Disconnect).
                if (primaryStage.getScene() != scene) {
                    return;
                }

                showLoginScreen();

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Connection lost");
                alert.setHeaderText("Disconnected from server");
                alert.setContentText("Connection to the server was lost.");
                alert.showAndWait();
            });
        });

        // Request all equipment only after the connection-lost handler is set.
        resourceController.requestEquipmentList();
    }

    // The server this client is connected to, for example "192.168.1.23:5555", for the screen's header.
    public String serverAddress() {
        return client.getHost() + ":" + client.getPort();
    }

    /**
     * Closes the connection when the application exits.
     */
    @Override
    public void stop() {
        client.setOnConnectionLost(null);

        if (client.isConnected()) {
            loginController.logout();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
