package common.ui;

import atlantafx.base.controls.Spacer;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;

/**
 * The light / dark look of the whole program (AtlantaFX "Primer" themes), and the switch that changes it.
 * Not called "Theme", because AtlantaFX already has a class with that name.
 */
public final class ThemeSwitch {
    private static final int ICON_SIZE = 16;
    // The look in use now. Only the JavaFX thread reads and writes it.
    private static boolean dark;

    private ThemeSwitch() {
    }

    // Gives every window of the program the light or the dark theme, including dialogs,
    // with the CrisisSync colors on top of it (Palette).
    // Everything colored with Styles or Tone changes with it at once.
    public static void apply(boolean dark) {
        ThemeSwitch.dark = dark;
        Application.setUserAgentStylesheet(dark
                ? new PrimerDark().getUserAgentStylesheet()
                : new PrimerLight().getUserAgentStylesheet());
        Palette.use(dark);
    }

    // A sun, a switch and a moon. On = dark. A new switch starts in the look that is in use now,
    // so a screen opened later (for example after reconnecting) shows the right position.
    public static HBox create() {
        ToggleSwitch toggle = new ToggleSwitch();
        toggle.setSelected(dark);
        toggle.selectedProperty().addListener((obs, wasDark, isDark) -> apply(isDark));
        Tooltip.install(toggle, new Tooltip("Light / dark"));

        HBox box = new HBox(UiKit.SMALL_GAP,
                UiKit.mutedIcon(Feather.SUN, ICON_SIZE), toggle, UiKit.mutedIcon(Feather.MOON, ICON_SIZE));
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // The switch with a "Theme" caption on its left, one row wide, for the bottom of a sidebar.
    public static HBox createRow() {
        HBox row = new HBox(UiKit.caption("Theme"), new Spacer(), create());
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
