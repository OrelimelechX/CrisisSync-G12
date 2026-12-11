package server.boundary;

import atlantafx.base.controls.Card;
import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;

import java.util.List;

/**
 * The bottom strip of the monitor screen: the log, one line per event.
 * Each line shows the time, the tag as a colored badge and the text.
 * It keeps only the newest MAX_LINES lines, so a long run does not fill the memory.
 */
public class LogPanel extends Card {
    // Older lines are removed from the top, all at once.
    static final int MAX_LINES = 2000;
    // Every badge has the same width, so the text after it starts at the same place (fits DISCONNECTED).
    private static final double TAG_WIDTH = 104;
    private static final double FONT_SIZE = 12;

    private final ListView<LogEntry> lines = new ListView<>();
    // Checked: every new line scrolls the log down. Unchecked: the log stays where the user scrolled.
    private final CheckBox autoScroll = new CheckBox("Auto-scroll");
    // What else to clear with the log (the screen clears the conflicts and their counters).
    private Runnable onClear = () -> { };

    public LogPanel() {
        lines.setCellFactory(list -> new LogCell());
        // Theme options: lower rows, two shades one after the other, no frame of its own inside the card.
        lines.getStyleClass().addAll(Styles.DENSE, Styles.STRIPED, Tweaks.EDGE_TO_EDGE);
        lines.setPlaceholder(UiKit.hint("The log is empty."));

        Button clearButton = new Button("Clear", UiKit.buttonIcon(Feather.TRASH_2));
        clearButton.getStyleClass().addAll(Styles.SMALL, Styles.BUTTON_OUTLINED);
        clearButton.setTooltip(new Tooltip("Clears the log, the conflicts and the Won / Blocked counters"));
        clearButton.setOnAction(e -> clear());
        autoScroll.setSelected(true);
        // Checking Auto-scroll again jumps straight to the newest line.
        autoScroll.selectedProperty().addListener((obs, wasOn, isOn) -> {
            if (isOn) {
                scrollToEnd();
            }
        });

        HBox header = new HBox(UiKit.GAP, UiKit.title("Log", Feather.TERMINAL), new Spacer(), autoScroll, clearButton);
        header.setAlignment(Pos.CENTER_LEFT);
        setHeader(header);
        setBody(lines);
    }

    // Adds lines at the bottom of the log. Only on the JavaFX thread.
    public void appendAll(List<String> newLines) {
        var items = lines.getItems();
        items.addAll(newLines.stream().map(LogEntry::parse).toList());
        int extra = items.size() - MAX_LINES;
        if (extra > 0) {
            items.remove(0, extra);
        }
        if (autoScroll.isSelected()) {
            scrollToEnd();
        }
    }

    // Empties the log (and what the screen asked to clear with it), for a clean start before a demo.
    public void clear() {
        lines.getItems().clear();
        onClear.run();
    }

    public void setOnClear(Runnable onClear) {
        this.onClear = onClear;
    }

    // Shows the newest line. An empty log (right after Clear) has nothing to scroll to.
    private void scrollToEnd() {
        if (!lines.getItems().isEmpty()) {
            lines.scrollTo(lines.getItems().size() - 1);
        }
    }

    /**
     * One row of the log. Its parts are built once, here; JavaFX reuses the row while scrolling,
     * and updateItem only changes the texts and the color classes.
     */
    private static final class LogCell extends ListCell<LogEntry> {
        private final Label time = new Label();
        private final Label tag = UiKit.badge("", Tone.NEUTRAL);
        private final Label text = new Label();
        private final HBox row = new HBox(8, time, tag, text);

        LogCell() {
            time.setFont(MonitorStyles.mono(FONT_SIZE));
            time.getStyleClass().add(Styles.TEXT_MUTED);
            text.setFont(MonitorStyles.mono(FONT_SIZE));
            tag.setMinWidth(TAG_WIDTH);
            tag.setPrefWidth(TAG_WIDTH);
            // A line without a tag takes no room for a badge.
            tag.managedProperty().bind(tag.visibleProperty());
            row.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(LogEntry entry, boolean empty) {
            super.updateItem(entry, empty);
            setText(null);
            if (empty || entry == null) {
                setGraphic(null);
                return;
            }
            time.setText(entry.time());
            text.setText(entry.text());

            Tone tone = MonitorStyles.logTone(entry.tag());
            tag.setVisible(tone != null);
            if (tone != null) {
                tag.setText(entry.tag());
                tone.paint(tag);
            }

            // A race result (green WON, red BLOCKED or ERROR) is written bold in its own color,
            // so it stands out. A failure is red. Anything else keeps the theme's text color.
            boolean result = tone == Tone.SUCCESS || tone == Tone.DANGER;
            Tone textTone = result ? tone : entry.failed() ? Tone.DANGER : null;
            if (textTone != null) {
                textTone.paintText(text);
            } else {
                Tone.clear(text);
            }
            text.setFont(result ? MonitorStyles.monoBold(FONT_SIZE) : MonitorStyles.mono(FONT_SIZE));
            setGraphic(row);
        }
    }
}
