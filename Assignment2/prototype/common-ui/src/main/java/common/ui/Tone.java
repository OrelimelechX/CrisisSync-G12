package common.ui;

import atlantafx.base.theme.Styles;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * What a colored part means: success (green), danger (red), warning (yellow), accent (the palette's orchid)
 * or neutral (gray).
 * A Tone holds no color of its own. It only adds AtlantaFX style classes, and the theme (light or dark)
 * decides the real color. So when the user switches the theme, every badge changes with it.
 */
public enum Tone {
    SUCCESS(Styles.BG_SUCCESS_MUTED, Styles.SUCCESS),
    DANGER(Styles.BG_DANGER_MUTED, Styles.DANGER),
    WARNING(Styles.BG_WARNING_MUTED, Styles.WARNING),
    ACCENT(Styles.BG_ACCENT_MUTED, Styles.ACCENT),
    // Gray: a soft background, and the theme's normal text color.
    NEUTRAL(Styles.BG_NEUTRAL_MUTED, null);

    // Every class any tone adds, so paint() can remove the previous tone first.
    private static final List<String> ALL_CLASSES = new ArrayList<>();

    static {
        for (Tone tone : values()) {
            ALL_CLASSES.add(tone.backgroundClass);
            if (tone.textClass != null) {
                ALL_CLASSES.add(tone.textClass);
            }
        }
    }

    private final String backgroundClass;
    private final String textClass;

    Tone(String backgroundClass, String textClass) {
        this.backgroundClass = backgroundClass;
        this.textClass = textClass;
    }

    // A soft background and text (and icon) in the same color: a badge, or the square behind a tile's icon.
    // The previous tone is removed first, because JavaFX reuses table cells and a badge may change
    // its color later (for example Stopped -> Running).
    public void paint(Node node) {
        clear(node);
        node.getStyleClass().add(backgroundClass);
        if (textClass != null) {
            node.getStyleClass().add(textClass);
        }
    }

    // Only the text (and the icon of a Label) in this color, no background.
    public void paintText(Node node) {
        clear(node);
        if (textClass != null) {
            node.getStyleClass().add(textClass);
        }
    }

    // Removes any tone from the node: back to the theme's normal look.
    public static void clear(Node node) {
        node.getStyleClass().removeAll(ALL_CLASSES);
    }
}
