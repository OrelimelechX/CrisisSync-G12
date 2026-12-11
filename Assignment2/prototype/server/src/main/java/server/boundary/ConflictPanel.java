package server.boundary;

import atlantafx.base.controls.Card;
import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import server.control.AttemptResult;
import server.control.LockAttempt;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * The conflicts card of the monitor screen: who won, who was blocked and why, one card per conflict.
 * Built from the LockAttempt events the server sends, never from the text of the log,
 * so changing the wording of a log line cannot break it.
 * It also counts every WON and BLOCKED try since the last Clear, for the tiles.
 */
public class ConflictPanel extends Card {
    // The newest cards are kept; older ones are removed.
    static final int MAX_CARDS = 50;
    // Losers listed one per line; the rest become "+N more blocked" (for example 100 clients at once).
    static final int MAX_LISTED_BLOCKED = 5;
    // Groups remembered so a late loser still joins its winner. The oldest are forgotten first.
    private static final int MAX_TRACKED = 500;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final ListView<Conflict> cards = new ListView<>();
    // Every group of tries, also those with a winner only, by (item, version seen).
    private final Map<Conflict.Key, Conflict> groups = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Conflict.Key, Conflict> eldest) {
            return size() > MAX_TRACKED;
        }
    };
    // Turns a client number into its name, for example 2 -> "#2 FIELD-LAPTOP".
    private final IntFunction<String> clientName;
    private int wonCount;
    private int blockedCount;
    // Called after every change, so the screen can refresh its tiles.
    private Runnable onChange = () -> { };

    public ConflictPanel(IntFunction<String> clientName) {
        this.clientName = clientName;
        cards.setCellFactory(list -> new ConflictCell());
        cards.getStyleClass().addAll(Styles.STRIPED, Tweaks.EDGE_TO_EDGE);
        cards.setPlaceholder(UiKit.emptyState(Feather.ZAP,
                "No conflicts yet. They show up when clients change the same item at once."));

        VBox header = new VBox(2, UiKit.title("Conflicts", Feather.ZAP),
                UiKit.caption("Clients that saw the same version of an item: one wins, the others are blocked."));
        setHeader(header);
        setBody(cards);
    }

    // New tries from the server. Only on the JavaFX thread.
    public void addAll(List<LockAttempt> attempts) {
        var items = cards.getItems();
        for (LockAttempt attempt : attempts) {
            if (attempt.result().isBlocked()) {
                blockedCount++;
            } else {
                wonCount++;
            }
            Conflict conflict = groups.computeIfAbsent(Conflict.Key.of(attempt), Conflict::new);
            conflict.add(attempt);
            if (conflict.hasBlocked()) {
                // The same card again, moved to the top with its new line.
                items.remove(conflict);
                items.add(0, conflict);
            }
        }
        if (items.size() > MAX_CARDS) {
            items.remove(MAX_CARDS, items.size());
        }
        onChange.run();
    }

    // Removes all cards and resets the counters (with the log's Clear button).
    public void clear() {
        cards.getItems().clear();
        groups.clear();
        wonCount = 0;
        blockedCount = 0;
        onChange.run();
    }

    public int wonCount() {
        return wonCount;
    }

    public int blockedCount() {
        return blockedCount;
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** One card: "Item 101", "1 won", "2 blocked", the time, then one line per client. */
    private final class ConflictCell extends ListCell<Conflict> {
        private final VBox box = new VBox(4);

        ConflictCell() {
            box.setPadding(new Insets(6, 0, 6, 0));
        }

        @Override
        protected void updateItem(Conflict conflict, boolean empty) {
            super.updateItem(conflict, empty);
            setText(null);
            if (empty || conflict == null) {
                setGraphic(null);
                return;
            }
            // A card has few lines and there are at most 50 cards, so it is simply built again.
            box.getChildren().setAll(header(conflict));
            if (conflict.winner() != null) {
                box.getChildren().add(line(conflict.winner()));
            }
            List<LockAttempt> blocked = conflict.blocked();
            blocked.stream().limit(MAX_LISTED_BLOCKED).forEach(attempt -> box.getChildren().add(line(attempt)));
            if (blocked.size() > MAX_LISTED_BLOCKED) {
                Label more = UiKit.caption("+" + (blocked.size() - MAX_LISTED_BLOCKED) + " more blocked");
                more.setPadding(new Insets(0, 0, 0, 22));
                box.getChildren().add(more);
            }
            setGraphic(box);
        }

        private HBox header(Conflict conflict) {
            Label item = new Label("Item " + conflict.equipmentId(), UiKit.icon(Feather.PACKAGE, 14));
            item.getStyleClass().add(Styles.TEXT_BOLD);
            Label won = UiKit.badge((conflict.winner() == null ? 0 : 1) + " won", Tone.SUCCESS);
            Label lost = UiKit.badge(conflict.blocked().size() + " blocked", Tone.DANGER);
            Label time = UiKit.caption(TIME.format(Instant.ofEpochMilli(conflict.lastAtMillis())), Feather.CLOCK);

            HBox header = new HBox(UiKit.SMALL_GAP, item, won, lost, new Spacer(), time);
            header.setAlignment(Pos.CENTER_LEFT);
            return header;
        }

        // "✓ #1 DISPATCH-PC  won · v4 → v5" or "✗ #2 FIELD-LAPTOP  blocked · now v5 · waited 2.0 s".
        private HBox line(LockAttempt attempt) {
            Label name = new Label(clientName.apply(attempt.clientId()));
            name.getStyleClass().add(Styles.TEXT_BOLD);

            HBox line = new HBox(UiKit.SMALL_GAP, resultMark(attempt.result()), name, UiKit.caption(describe(attempt)));
            line.setAlignment(Pos.CENTER_LEFT);
            line.setPadding(new Insets(0, 0, 0, 4));
            return line;
        }

        // A check (won), an x (blocked by the version) or a clock (waited too long), in green or red.
        private Label resultMark(AttemptResult result) {
            Ikon ikon = switch (result) {
                case WON -> Feather.CHECK_CIRCLE;
                case BLOCKED_VERSION -> Feather.X_CIRCLE;
                case BLOCKED_TIMEOUT -> Feather.CLOCK;
            };
            Label mark = new Label(null, UiKit.icon(ikon, 14));
            (result == AttemptResult.WON ? Tone.SUCCESS : Tone.DANGER).paintText(mark);
            return mark;
        }

        private static String describe(LockAttempt attempt) {
            return switch (attempt.result()) {
                case WON -> "won · " + attempt.detail();
                case BLOCKED_VERSION -> "blocked · " + attempt.detail()
                        + String.format(" · waited %.1f s", attempt.waitedMillis() / 1000.0);
                case BLOCKED_TIMEOUT -> "blocked · " + attempt.detail();
            };
        }
    }
}
