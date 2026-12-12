package server.boundary;

import atlantafx.base.controls.Card;
import atlantafx.base.theme.Styles;
import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import common.ui.PowerButton;
import common.ui.Sidebar;
import common.ui.StatTile;
import common.ui.ThemeSwitch;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import server.control.CrisisSyncServer;
import server.control.LockAttempt;
import server.control.ResourceController;
import server.control.ServerEvents;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.List;

/**
 * The server's monitor window ("control center"): starts and stops the server, shows the conflicts
 * (who won an item, who was blocked and why), four number tiles, the connected clients and a live log.
 * The window is built from parts: ConflictPanel, ClientTablePanel and LogPanel, plus the shared kit
 * in common.ui (the sidebar, badges, tiles, the power button, the light / dark switch). This class puts them together
 * and runs the buttons. Colors come only from the AtlantaFX theme, so the light / dark switch changes everything.
 */
public class ServerMonitorScreen extends Application implements ServerEvents {
    // The database is fixed in the URL, so the header can show its name.
    private static final String DB_NAME = "crisissync_proto";
    // MySQL address. connectTimeout: a wrong host fails after 3 seconds instead of freezing the window.
    private static final String DB_URL_FORMAT = "jdbc:mysql://%s:3306/" + DB_NAME + "?connectTimeout=3000";
    // The window title; setRunning() adds " - Running" or " - Stopped" after it.
    private static final String TITLE = "CrisisSync Server Monitor";
    // Lock hold when the window opens: long enough to see the race wait in the log.
    private static final int DEFAULT_LOCK_HOLD_MILLIS = 2000;
    // The step of the Lock hold spinner.
    private static final int LOCK_HOLD_STEP_MILLIS = 500;
    // Width of the right column (tiles and clients); the conflicts take the rest.
    private static final double RIGHT_COLUMN_WIDTH = 420;
    // Where the bar between the middle and the log starts: the log gets the lower 30% of the page.
    private static final double LOG_DIVIDER_START = 0.7;
    // The bar cannot squeeze the log below its title and two lines, or the middle below its tiles and a few clients.
    private static final double LOG_MIN_HEIGHT = 120;
    private static final double CENTER_MIN_HEIGHT = 320;

    // The three fields named as in the class diagram.
    private TextField portField;
    private ClientTablePanel clientTable;
    private LogPanel logView;

    private ConflictPanel conflictPanel;
    private TextField hostField;
    private TextField userField;
    private PasswordField passwordField;
    private Spinner<Integer> lockHoldSpinner;
    private PowerButton powerButton;

    // Sidebar: "Running · 00:12:44" / "Stopped", and the address the clients type.
    private Label stateBadge;
    private Label addressLabel;
    private Button copyButton;
    // While stopped the settings are fields; while running they become two locked badges.
    private VBox settingsFields;
    private VBox settingsBadges;
    private Label portBadge;
    private Label databaseBadge;
    // The numbers of the tiles.
    private Label connectedValue;
    private Label wonValue;
    private Label blockedValue;

    // Ticks once a second while the server runs, to show how long it has been running.
    private final Timeline uptimeClock = new Timeline(new KeyFrame(Duration.seconds(1), e -> showUptime()));
    private long startedAtMillis;
    // Log lines and tries arrive on the clients' threads; these pass them to the screen in groups.
    private final FxBatch<String> logLines = new FxBatch<>(lines -> logView.appendAll(lines));
    private final FxBatch<LockAttempt> attempts = new FxBatch<>(list -> conflictPanel.addAll(list));
    // Kept so setRunning() can change the window title.
    private Stage stage;

    // Created when the server starts, null while it is stopped.
    private CrisisSyncServer server;
    private ResourceController controller;

    @Override
    public void start(Stage stage) {
        // The theme: gives every button, field, list and card its look. The window always opens light.
        ThemeSwitch.apply(false);

        this.stage = stage;
        clientTable = new ClientTablePanel();
        logView = new LogPanel();
        conflictPanel = new ConflictPanel(clientTable::displayName);

        // The sidebar on the left; the page on the right: the conflicts, the tiles and the clients above the log.
        SplitPane page = buildPage();
        BorderPane.setMargin(page, new Insets(UiKit.PAGE_PADDING));
        BorderPane root = new BorderPane(page, null, null, null, buildSidebar().withEdge());
        root.getStyleClass().add(Styles.BG_SUBTLE);

        // The tiles refresh on every change in the clients list or in the conflicts.
        clientTable.getItems().addListener((ListChangeListener<ClientRow>) change -> updateTiles());
        conflictPanel.setOnChange(this::updateTiles);
        // Clear in the log also clears the conflicts and their counters.
        logView.setOnClear(conflictPanel::clear);
        updateTiles();

        stage.setScene(new Scene(root, 1280, 800));
        // Closing the window also stops the server, otherwise its threads keep the program running.
        stage.setOnCloseRequest(e -> onStopServer());
        // Fills the title and the "Stopped" badge before the window opens.
        setRunning(false);
        stage.show();
    }

    // ----- Building the window -----

    /**
     * The sidebar, from top to bottom: the program's name, the state, the address the clients type,
     * the settings, the big power button in the free room under them, and the light / dark switch.
     */
    private Sidebar buildSidebar() {
        powerButton = new PowerButton("Start server", "Stop server");
        // One button: it starts a stopped server and stops a running one.
        powerButton.setOnAction(e -> {
            if (server == null) {
                onStartServer();
            } else {
                onStopServer();
            }
        });
        stateBadge = UiKit.badge("Stopped", Tone.NEUTRAL, Feather.PAUSE_CIRCLE);

        addressLabel = new Label();
        addressLabel.setFont(MonitorStyles.monoBold(16));
        copyButton = UiKit.iconButton(Feather.COPY, "Copy the address");
        copyButton.setOnAction(e -> copyAddress());
        HBox addressRow = new HBox(UiKit.SMALL_GAP, addressLabel, copyButton);
        addressRow.setAlignment(Pos.CENTER_LEFT);
        VBox address = new VBox(UiKit.SMALL_GAP, UiKit.caption("Clients connect to", Feather.WIFI), addressRow);

        Sidebar sidebar = new Sidebar(Feather.SERVER, "Server");
        sidebar.setSections(stateBadge, address, buildSettings());
        // Under the settings, where the hand goes after filling them in.
        sidebar.setMiddle(powerButton);
        sidebar.setFooter(ThemeSwitch.createRow());
        return sidebar;
    }

    // Port and MySQL settings, one under the other. While stopped: fields to fill. While running: locked badges.
    private VBox buildSettings() {
        portField = new TextField("5555");
        hostField = new TextField("localhost");
        userField = new TextField("root");
        passwordField = new PasswordField();
        settingsFields = new VBox(UiKit.GAP,
                UiKit.field("Port", Feather.HASH, portField),
                UiKit.field("MySQL host", Feather.DATABASE, hostField),
                UiKit.field("User", Feather.USER, userField),
                UiKit.field("Password", Feather.KEY, passwordField));

        portBadge = UiKit.badge("", Tone.NEUTRAL, Feather.HASH);
        databaseBadge = UiKit.badge("", Tone.NEUTRAL, Feather.DATABASE);
        settingsBadges = new VBox(UiKit.SMALL_GAP, portBadge, databaseBadge);

        // One on top of the other, and both keep their room: the power button under them
        // does not jump when the server starts and the fields turn into badges.
        StackPane fieldsOrBadges = new StackPane(settingsFields, settingsBadges);
        fieldsOrBadges.setAlignment(Pos.TOP_LEFT);
        return new VBox(UiKit.SMALL_GAP, UiKit.caption("Settings"), fieldsOrBadges);
    }

    /**
     * The page: the conflicts, the tiles and the clients above, the log below.
     * The bar between them is dragged to show more or fewer log lines.
     */
    private SplitPane buildPage() {
        HBox center = buildCenter();
        center.setMinHeight(CENTER_MIN_HEIGHT);
        logView.setMinHeight(LOG_MIN_HEIGHT);
        // Half a gap on each side of the bar, so it does not touch the cards.
        center.setPadding(new Insets(0, 0, UiKit.GAP / 2, 0));
        StackPane log = new StackPane(logView);
        log.setPadding(new Insets(UiKit.GAP / 2, 0, 0, 0));

        SplitPane page = new SplitPane(center, log);
        page.setOrientation(Orientation.VERTICAL);
        page.setDividerPositions(LOG_DIVIDER_START);
        // A taller window gives the new room to the middle; the log keeps the height it was dragged to.
        SplitPane.setResizableWithParent(log, false);
        return page;
    }

    // The middle: the conflicts on the left; the tiles and the clients on the right.
    private HBox buildCenter() {
        Card clientsCard = UiKit.card(UiKit.title("Clients", Feather.USERS), clientTable);
        VBox right = new VBox(UiKit.GAP, buildTiles(), clientsCard);
        VBox.setVgrow(clientsCard, Priority.ALWAYS);
        right.setPrefWidth(RIGHT_COLUMN_WIDTH);
        right.setMinWidth(RIGHT_COLUMN_WIDTH);

        HBox center = new HBox(UiKit.GAP, conflictPanel, right);
        HBox.setHgrow(conflictPanel, Priority.ALWAYS);
        return center;
    }

    // Four tiles in two rows: connected, won, blocked, and Lock hold (which is also its control).
    private GridPane buildTiles() {
        connectedValue = StatTile.valueLabel();
        wonValue = StatTile.valueLabel();
        blockedValue = StatTile.valueLabel();

        // 0, 500, ..., 4000: a wrong value cannot be chosen. Works also while the server runs.
        lockHoldSpinner = new Spinner<>(0, ResourceController.MAX_LOCK_HOLD_MILLIS,
                DEFAULT_LOCK_HOLD_MILLIS, LOCK_HOLD_STEP_MILLIS);
        lockHoldSpinner.setPrefWidth(110);
        lockHoldSpinner.setTooltip(new Tooltip("How long the winner keeps the lock before saving (demo)"));
        lockHoldSpinner.valueProperty().addListener((obs, oldValue, newValue) -> applyLockHold());

        GridPane tiles = new GridPane(UiKit.GAP, UiKit.GAP);
        tiles.add(tile(new StatTile(Feather.USERS, Tone.ACCENT, "Connected", connectedValue)), 0, 0);
        tiles.add(tile(new StatTile(Feather.AWARD, Tone.SUCCESS, "Won", wonValue)), 1, 0);
        tiles.add(tile(new StatTile(Feather.SLASH, Tone.DANGER, "Blocked", blockedValue)), 0, 1);
        tiles.add(tile(new StatTile(Feather.LOCK, Tone.WARNING, "Lock hold (ms)", lockHoldSpinner)), 1, 1);
        // Two columns of the same width.
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            tiles.getColumnConstraints().add(column);
        }
        return tiles;
    }

    // A tile fills its cell of the grid.
    private static StatTile tile(StatTile tile) {
        tile.setMaxWidth(Double.MAX_VALUE);
        return tile;
    }

    // ----- Buttons -----

    // Start: reads the fields, checks MySQL, then starts listening.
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
        // A new controller on every start: give it the value already chosen in the tile.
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

    // Stop: disconnects every client and stops listening.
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
        controller = null;
        setRunning(false);
    }

    // Start did not work: forget the half-built server and tell the user why.
    private void startFailed(String message) {
        server = null;
        controller = null;
        showError(message);
    }

    // Puts "192.168.1.23:5555" on the clipboard; the icon shows a check for a second.
    private void copyAddress() {
        ClipboardContent content = new ClipboardContent();
        content.putString(localIpAddress() + ":" + portField.getText().trim());
        Clipboard.getSystemClipboard().setContent(content);

        FontIcon icon = (FontIcon) copyButton.getGraphic();
        icon.setIconCode(Feather.CHECK);
        PauseTransition back = new PauseTransition(Duration.seconds(1));
        back.setOnFinished(e -> icon.setIconCode(Feather.COPY));
        back.play();
    }

    // ----- ServerEvents: called by the server on a client's thread -----

    @Override
    public void log(String line) {
        logLines.post(line);
    }

    @Override
    public void clientConnected(int clientId, String ip, String hostName) {
        Platform.runLater(() -> showClientConnected(clientId, ip, hostName));
    }

    @Override
    public void clientDisconnected(int clientId) {
        Platform.runLater(() -> showClientDisconnected(clientId));
    }

    @Override
    public void lockAttemptFinished(LockAttempt attempt) {
        attempts.post(attempt);
    }

    // ----- Screen updates, named as in the class diagram. Only on the JavaFX thread -----

    public void appendLog(String line) {
        logView.appendAll(List.of(line));
    }

    public void showClientConnected(int clientId, String ip, String hostName) {
        clientTable.showConnected(clientId, ip, hostName);
    }

    public void showClientDisconnected(int clientId) {
        clientTable.showDisconnected(clientId);
    }

    // While the server runs: the settings are locked badges, the power button stops, the address is shown.
    // While stopped: the other way round.
    private void setRunning(boolean running) {
        powerButton.setOn(running);
        settingsFields.setVisible(!running);
        settingsBadges.setVisible(running);
        String host = hostField.getText().trim();
        portBadge.setText("port " + portField.getText().trim());
        databaseBadge.setText(DB_NAME + " @ " + host);
        databaseBadge.setTooltip(new Tooltip("MySQL user: " + userField.getText().trim()));

        addressLabel.setText(running ? localIpAddress() + " : " + portField.getText().trim() : "not running");
        copyButton.setDisable(!running);
        clientTable.setRunning(running);

        ((FontIcon) stateBadge.getGraphic()).setIconCode(running ? Feather.RADIO : Feather.PAUSE_CIRCLE);
        (running ? Tone.SUCCESS : Tone.NEUTRAL).paint(stateBadge);
        if (running) {
            startedAtMillis = System.currentTimeMillis();
            uptimeClock.setCycleCount(Animation.INDEFINITE);
            uptimeClock.play();
            showUptime();
        } else {
            uptimeClock.stop();
            stateBadge.setText("Stopped");
        }
        // The title shows the state also when the window is minimized.
        stage.setTitle(TITLE + (running ? " - Running" : " - Stopped"));
    }

    // "Running · 00:12:44": how long since the server started.
    private void showUptime() {
        long seconds = (System.currentTimeMillis() - startedAtMillis) / 1000;
        stateBadge.setText(String.format("Running · %02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60));
    }

    // Connected clients, and the race results since the last Clear.
    private void updateTiles() {
        connectedValue.setText(clientTable.connectedCount() + " of " + clientTable.getItems().size());
        wonValue.setText(String.valueOf(conflictPanel.wonCount()));
        blockedValue.setText(String.valueOf(conflictPanel.blockedCount()));
    }

    // Passes the chosen Lock hold to the controller.
    private void applyLockHold() {
        if (controller != null) {
            controller.setLockHoldMillis(lockHoldSpinner.getValue());
        }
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

    // This computer's address on the network, the one the clients type.
    // Connecting a UDP socket sends nothing: it only asks Windows which network card leads out,
    // so we get the Wi-Fi or Ethernet address and not a virtual adapter.
    private static String localIpAddress() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("8.8.8.8"), 53);
            return socket.getLocalAddress().getHostAddress();
        } catch (IOException | UncheckedIOException e) {
            return "unknown (run ipconfig)";
        }
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
