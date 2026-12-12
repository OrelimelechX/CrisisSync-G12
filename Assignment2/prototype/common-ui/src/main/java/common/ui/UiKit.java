package common.ui;

import atlantafx.base.controls.Card;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.theme.Styles;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Small building blocks both screens use: icons, titles, captions, badges and spacing.
 * Only static helpers, so there are no objects of it.
 * The rule of the kit: sizes, spacing and fonts are set here in Java; colors come only from
 * AtlantaFX style classes (Styles, Tone), never from setTextFill or setStyle with a color,
 * because a color set in code would not change with the light / dark switch.
 * The colors themselves are written only in the palette files (see Palette).
 */
public final class UiKit {
    // Space between cards, and inside a card between its parts.
    public static final double GAP = 10;
    // Space between small things in one row, for example an icon and its text.
    public static final double SMALL_GAP = 6;
    // Space between a card's frame and what is inside it.
    public static final double PADDING = 12;
    // Space around a page, and between the parts of a sidebar.
    public static final double PAGE_PADDING = 16;
    // Round corners of badges, tiles and icon squares.
    public static final double CORNER_RADIUS = 8;

    private static final int BUTTON_ICON_SIZE = 14;
    // The small icon of a badge or of a caption.
    private static final int SMALL_ICON_SIZE = 12;
    private static final int EMPTY_STATE_ICON_SIZE = 32;

    private UiKit() {
    }

    // ----- Icons (Ikonli, Feather set) -----

    // An icon in the theme's normal text color. Used as the graphic of a Label or a Button,
    // which then decides its color (for example a muted Label makes its icon muted too).
    public static FontIcon icon(Ikon ikon, int size) {
        FontIcon icon = new FontIcon(ikon);
        icon.setIconSize(size);
        return icon;
    }

    // An icon on its own, in gray. It sits inside a Label because the theme colors a Label's icon,
    // so it also changes with the light / dark switch.
    public static Label mutedIcon(Ikon ikon, int size) {
        Label label = new Label(null, icon(ikon, size));
        label.getStyleClass().add(Styles.TEXT_MUTED);
        return label;
    }

    // A small icon for a button with text. The button colors it like its text.
    public static FontIcon buttonIcon(Ikon ikon) {
        return icon(ikon, BUTTON_ICON_SIZE);
    }

    // An icon in a small rounded colored square, for example in a number tile or before a client's name.
    // A Label, so the theme colors the icon like the square's text.
    public static Label iconSquare(Ikon ikon, int size, Tone tone) {
        Label square = new Label(null, icon(ikon, size));
        square.setPadding(new Insets(size / 2.0 - 1));
        round(square);
        tone.paint(square);
        return square;
    }

    // A button that is only an icon, without a frame, for example Refresh or Copy.
    // It has no text, so the tooltip is what tells the user what it does.
    public static Button iconButton(Ikon ikon, String tooltip) {
        Button button = new Button(null, buttonIcon(ikon));
        button.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        button.setTooltip(new Tooltip(tooltip));
        button.setAccessibleText(tooltip);
        return button;
    }

    // ----- Text -----

    // The name of the program at the top of a window, with its icon.
    public static Label appTitle(String text, Ikon ikon) {
        return titled(text, ikon, 20, Styles.TITLE_3);
    }

    // The title of a card, for example "Clients" with a people icon.
    public static Label title(String text, Ikon ikon) {
        return titled(text, ikon, 16, Styles.TITLE_4);
    }

    private static Label titled(String text, Ikon ikon, int iconSize, String titleClass) {
        Label label = new Label(text, icon(ikon, iconSize));
        label.getStyleClass().add(titleClass);
        label.setGraphicTextGap(8);
        return label;
    }

    // Small gray text, for example the caption above a field.
    public static Label caption(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);
        return label;
    }

    // The same, with a small icon before it, for example a clock before a time.
    public static Label caption(String text, Ikon ikon) {
        Label label = caption(text);
        label.setGraphic(icon(ikon, SMALL_ICON_SIZE));
        return label;
    }

    // Gray text of normal size, for example an explanation under a locked button.
    public static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add(Styles.TEXT_MUTED);
        label.setWrapText(true);
        return label;
    }

    // What an empty list shows instead of nothing: a big gray icon and a sentence under it.
    public static Label emptyState(Ikon ikon, String text) {
        Label label = new Label(text, icon(ikon, EMPTY_STATE_ICON_SIZE));
        label.getStyleClass().add(Styles.TEXT_MUTED);
        label.setContentDisplay(ContentDisplay.TOP);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setWrapText(true);
        label.setGraphicTextGap(GAP);
        label.setMaxWidth(320);
        return label;
    }

    // A field with its caption above it, for example "Port" over the port box.
    public static VBox field(String caption, Control control) {
        return new VBox(3, caption(caption), control);
    }

    // The same, with a small icon before the caption.
    public static VBox field(String caption, Ikon ikon, Control control) {
        return new VBox(3, caption(caption, ikon), control);
    }

    // A text field with a gray hint inside it and an icon on its left, for example a search box.
    public static CustomTextField textField(String prompt, Ikon ikon) {
        CustomTextField field = new CustomTextField();
        field.setPromptText(prompt);
        field.setLeft(icon(ikon, BUTTON_ICON_SIZE));
        return field;
    }

    // ----- Cards -----

    // An AtlantaFX card: a header on top (usually a title) and a body that takes the rest of the height.
    // Its background, frame and corners come from the theme.
    public static Card card(Node header, Node body) {
        Card card = new Card();
        card.setHeader(header);
        card.setBody(body);
        return card;
    }

    // ----- Badges -----

    // A small rounded colored label, for example a green "CONNECTED" or a red "Out of service".
    public static Label badge(String text, Tone tone) {
        Label badge = new Label(text);
        badge.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_BOLD);
        badge.setPadding(new Insets(2, 9, 2, 9));
        badge.setAlignment(Pos.CENTER);
        // A badge never shrinks into "DISCONNE...": it keeps the width of its whole word.
        badge.setMinWidth(Region.USE_PREF_SIZE);
        round(badge);
        tone.paint(badge);
        return badge;
    }

    // The same, with a small icon before the text. The icon takes the badge's color.
    public static Label badge(String text, Tone tone, Ikon ikon) {
        Label badge = badge(text, tone);
        badge.setGraphic(icon(ikon, SMALL_ICON_SIZE));
        return badge;
    }

    // ----- Shapes -----

    // Round corners for the background and the frame of a region.
    // Only a size is written here, never a color, so the theme still decides the color.
    public static void round(Region region) {
        region.setStyle("-fx-background-radius: " + CORNER_RADIUS + "; -fx-border-radius: " + CORNER_RADIUS + ";");
    }
}
