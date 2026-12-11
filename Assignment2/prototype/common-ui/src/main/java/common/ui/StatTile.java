package common.ui;

import atlantafx.base.theme.Styles;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * A number tile: an icon in a small colored square, a caption, and a value under it.
 * The value is any Node: usually a big number (see valueLabel), but it can also be a control,
 * for example the Lock hold Spinner in the server.
 */
public class StatTile extends HBox {
    private static final int ICON_SIZE = 18;

    public StatTile(Ikon ikon, Tone tone, String caption, Node value) {
        VBox text = new VBox(2, UiKit.caption(caption), value);
        text.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(UiKit.iconSquare(ikon, ICON_SIZE, tone), text);
        setSpacing(UiKit.GAP);
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(UiKit.PADDING));
        // Looks like a small card: the theme's card background and a thin frame.
        getStyleClass().addAll(Styles.BG_DEFAULT, Styles.BORDER_DEFAULT);
        UiKit.round(this);
    }

    // A big number for the value of a tile. Keep it and call setText to change the number.
    public static Label valueLabel() {
        Label label = new Label("0");
        label.getStyleClass().add(Styles.TITLE_3);
        return label;
    }
}
