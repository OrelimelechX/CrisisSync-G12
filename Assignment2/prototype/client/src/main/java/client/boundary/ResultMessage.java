package client.boundary;

import atlantafx.base.theme.Styles;
import common.ui.Tone;
import common.ui.UiKit;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The result of the last action, inside the details panel: an icon, a bold title, the text, and a close button.
 * Green for saved, red for a conflict, yellow for a change that was not allowed.
 * It does not block the screen like a dialog window, so the user can keep working.
 */
final class ResultMessage extends HBox {
    private final Label icon = new Label(null, UiKit.icon(Feather.INFO, 18));
    private final Label title = new Label();
    private final Label text = new Label();

    ResultMessage() {
        title.getStyleClass().add(Styles.TEXT_BOLD);
        text.setWrapText(true);
        // The whole text is always shown, never cut with "...".
        text.setMinHeight(Region.USE_PREF_SIZE);
        Button close = UiKit.iconButton(Feather.X, "Close");
        close.setOnAction(e -> hide());

        VBox words = new VBox(2, title, text);
        HBox.setHgrow(words, Priority.ALWAYS);
        getChildren().addAll(icon, words, close);
        setSpacing(UiKit.SMALL_GAP);
        setPadding(new Insets(8, 4, 8, 10));
        setAlignment(Pos.TOP_LEFT);
        UiKit.round(this);
        // Hidden: takes no room.
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    void show(Tone tone, String titleText, String message) {
        title.setText(titleText);
        text.setText(message);
        ((FontIcon) icon.getGraphic()).setIconCode(tone == Tone.SUCCESS ? Feather.CHECK_CIRCLE : Feather.ALERT_CIRCLE);
        tone.paint(this);
        tone.paintText(title);
        tone.paintText(icon);
        setVisible(true);
    }

    void hide() {
        setVisible(false);
    }
}
