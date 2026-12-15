package server.boundary;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.Predicate;

/**
 * The clients list of the monitor screen: one row per client, with its number, computer name,
 * IP, since when, and a green CONNECTED or red DISCONNECTED (the same words as the log).
 * A client that leaves keeps its row, in red.
 * (Was a TableView; a list with its own row reads better in a narrow column.)
 */
public class ClientTablePanel extends ListView<ClientRow> {
    private static final String STOPPED_TEXT = "The server is stopped. Press the power button to start it.";
    private static final String NO_CLIENTS_TEXT = "No clients yet. Connect a client to this server's address.";

    private final Label placeholder = UiKit.emptyState(Feather.USERS, STOPPED_TEXT);

    public ClientTablePanel() {
        setCellFactory(list -> new ClientCell());
        getStyleClass().addAll(Styles.STRIPED, Tweaks.EDGE_TO_EDGE);
        setPlaceholder(placeholder);
    }

    // The empty list explains what to do next: start the server, or connect a client.
    public void setRunning(boolean running) {
        placeholder.setText(running ? NO_CLIENTS_TEXT : STOPPED_TEXT);
    }

    // A client connected. If the same computer has a DISCONNECTED row, reuse it; otherwise add a row.
    // Only on the JavaFX thread, like every method here.
    public void showConnected(int clientId, String ip, String hostName) {
        ClientRow row = ClientRow.connected(clientId, ip, hostName);
        int index = indexOfRow(old -> old.ip().equals(ip) && !old.isConnected());
        if (index >= 0) {
            getItems().set(index, row);
        } else {
            getItems().add(row);
        }
    }

    // A client left: its row stays, in red.
    public void showDisconnected(int clientId) {
        int index = indexOfRow(row -> row.id() == clientId);
        if (index >= 0) {
            getItems().set(index, getItems().get(index).withStatus(ClientRow.DISCONNECTED));
        }
    }

    // How many rows are green right now.
    public long connectedCount() {
        return getItems().stream().filter(ClientRow::isConnected).count();
    }

    // The name of a client for the conflict cards, for example "#2 FIELD-LAPTOP".
    // A client whose row was reused by a newer connection shows only its number.
    public String displayName(int clientId) {
        int index = indexOfRow(row -> row.id() == clientId);
        return index >= 0 ? getItems().get(index).displayName() : "#" + clientId;
    }

    // The position of the first row that matches, or -1 when there is none.
    private int indexOfRow(Predicate<ClientRow> matches) {
        var rows = getItems();
        for (int i = 0; i < rows.size(); i++) {
            if (matches.test(rows.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /** One client: a computer icon, "#1 HOST" in bold, "ip · since" under it, and the status on the right. */
    private static final class ClientCell extends ListCell<ClientRow> {
        private final Label name = new Label();
        private final Label details = UiKit.caption("");
        private final Label status = new Label();
        private final HBox row;

        ClientCell() {
            Label computer = UiKit.iconSquare(Feather.MONITOR, 16, Tone.NEUTRAL);
            name.getStyleClass().add(Styles.TEXT_BOLD);
            status.setGraphic(UiKit.icon(Feather.CHECK_CIRCLE, 12));
            status.getStyleClass().add(Styles.TEXT_SMALL);
            // The status word is never cut: in a narrow column the name and the details shrink first.
            status.setMinWidth(Region.USE_PREF_SIZE);

            row = new HBox(UiKit.GAP, computer, new VBox(1, name, details), new Spacer(), status);
            row.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(ClientRow client, boolean empty) {
            super.updateItem(client, empty);
            setText(null);
            if (empty || client == null) {
                setGraphic(null);
                return;
            }
            name.setText(client.displayName());
            details.setText(client.ip() + " · since " + client.since());
            // Color and a word, so the status is clear also without colors (NFR-USA-02).
            // CONNECTED or DISCONNECTED: the words of the assignment and of the server log.
            status.setText(client.status());
            (client.isConnected() ? Tone.SUCCESS : Tone.DANGER).paintText(status);
            // The icon also differs (a check or an x), not only its color.
            ((FontIcon) status.getGraphic()).setIconCode(client.isConnected() ? Feather.CHECK_CIRCLE : Feather.X_CIRCLE);
            setGraphic(row);
        }
    }
}
