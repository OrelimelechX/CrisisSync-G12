package common.ui;

import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.stage.Window;

import java.util.Objects;

/**
 * The CrisisSync colors: teal and orchid, built by the golden ratio (see palette-light.css).
 * The colors themselves are only in the two stylesheets, palette-light.css and palette-dark.css;
 * kit.css holds the few rules that are not colors (for example how fast a tooltip opens).
 * This class puts kit.css and the right palette on every window of the program, including windows
 * opened later, so a screen never has to remember to add them.
 */
public final class Palette {
    /** The style class of a sidebar: inside it the colors are the teal ones, with white text. */
    public static final String SIDEBAR = "sidebar";

    private static final String KIT = stylesheet("kit.css");
    private static final String LIGHT = stylesheet("palette-light.css");
    private static final String DARK = stylesheet("palette-dark.css");

    // The look in use now, and whether we already follow new windows. Only the JavaFX thread uses them.
    private static boolean dark;
    private static boolean following;

    private Palette() {
    }

    // Gives every window, and every window opened from now on, the light or the dark colors.
    static void use(boolean dark) {
        Palette.dark = dark;
        if (!following) {
            following = true;
            Window.getWindows().forEach(Palette::follow);
            Window.getWindows().addListener((ListChangeListener<Window>) change -> {
                while (change.next()) {
                    change.getAddedSubList().forEach(Palette::follow);
                }
            });
        }
        Window.getWindows().forEach(window -> paint(window.getScene()));
    }

    // A window gets the colors now, and again whenever it shows another scene (for example login -> equipment).
    private static void follow(Window window) {
        paint(window.getScene());
        window.sceneProperty().addListener((obs, oldScene, newScene) -> paint(newScene));
    }

    // The old sheets are removed first, so a scene never holds both palettes or kit.css twice.
    private static void paint(Scene scene) {
        if (scene == null) {
            return;
        }
        scene.getStylesheets().removeAll(KIT, LIGHT, DARK);
        scene.getStylesheets().addAll(KIT, dark ? DARK : LIGHT);
    }

    private static String stylesheet(String name) {
        return Objects.requireNonNull(Palette.class.getResource(name), name + " is missing").toExternalForm();
    }
}
