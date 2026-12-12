package common.ui;

import atlantafx.base.theme.Styles;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * The teal sidebar on the left of a main screen (the server monitor, the client's equipment screen).
 * From top to bottom: "CrisisSync" with the screen's name under it, the screen's own sections,
 * the free room (which can hold one thing in its middle), and a footer at the bottom of the window.
 * Its colors come from the palette through the SIDEBAR style class: teal, with white text.
 */
public class Sidebar extends VBox {
    private static final double WIDTH = 250;
    private static final int BRAND_ICON_SIZE = 18;

    private final VBox sections = new VBox(UiKit.PAGE_PADDING);
    // The room left between the sections and the footer; it grows with the window.
    private final StackPane middle = new StackPane();
    private final VBox footer = new VBox(UiKit.GAP);

    // ikon and screenName: shown with the program's name, for example a server icon and "Server".
    public Sidebar(Ikon ikon, String screenName) {
        super(UiKit.PAGE_PADDING);
        // Takes all the free height, so the footer stays at the bottom of the window.
        VBox.setVgrow(middle, Priority.ALWAYS);
        getChildren().addAll(brand(ikon, screenName), sections, middle, footer);

        setPadding(new Insets(UiKit.PAGE_PADDING, UiKit.PADDING, UiKit.PAGE_PADDING, UiKit.PADDING));
        setPrefWidth(WIDTH);
        setMinWidth(WIDTH);
        // Inside the sidebar the theme's colors are the sidebar's (see palette-light.css).
        getStyleClass().addAll(Palette.SIDEBAR, Styles.BG_DEFAULT);
    }

    // The screen's parts under the name, from top to bottom.
    public void setSections(Node... parts) {
        sections.getChildren().setAll(parts);
    }

    // One thing in the middle of the free room under the sections, for example the server's power button.
    public void setMiddle(Node node) {
        middle.getChildren().setAll(node);
    }

    // The bottom of the sidebar, under a line, from top to bottom (for example the light / dark switch).
    public void setFooter(Node... items) {
        footer.getChildren().setAll(new Separator());
        footer.getChildren().addAll(items);
    }

    // The sidebar with a thin line on its right, for the left side of the window.
    public HBox withEdge() {
        // Without the separator's usual side space, so the line touches the sidebar.
        Separator line = new Separator(Orientation.VERTICAL);
        line.setPadding(Insets.EMPTY);
        return new HBox(this, line);
    }

    // "CrisisSync" in bold, the screen's name under it, and the icon in an accent square on the left.
    private static HBox brand(Ikon ikon, String screenName) {
        Label appName = new Label("CrisisSync");
        appName.getStyleClass().addAll(Styles.TITLE_4, Styles.TEXT_BOLD);
        HBox brand = new HBox(UiKit.GAP, UiKit.iconSquare(ikon, BRAND_ICON_SIZE, Tone.ACCENT),
                new VBox(appName, UiKit.caption(screenName)));
        brand.setAlignment(Pos.CENTER_LEFT);
        return brand;
    }
}
