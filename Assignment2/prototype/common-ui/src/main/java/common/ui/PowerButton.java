package common.ui;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.feather.Feather;

/**
 * A big round power button with two states.
 * Off: green, pressing it turns something on (the server: "Start server").
 * On: red, pressing it turns it off (the server: "Stop server").
 * Both are filled, so the white icon stays readable also on the teal sidebar.
 * Only for something that really starts and stops; leaving a screen (the client's Disconnect) is a plain button.
 * The button only shows the state; what a press does is set by the screen with setOnAction.
 */
public class PowerButton extends Button {
    private static final int ICON_SIZE = 32;
    private static final double SIZE = 76;

    private final String offText;
    private final String onText;
    private final Tooltip tooltip = new Tooltip();

    // offText / onText: what a press does in each state. Shown as the tooltip, since the button has no text.
    public PowerButton(String offText, String onText) {
        super(null, UiKit.icon(Feather.POWER, ICON_SIZE));
        this.offText = offText;
        this.onText = onText;
        getStyleClass().add(Styles.BUTTON_CIRCLE);
        setMinSize(SIZE, SIZE);
        setPrefSize(SIZE, SIZE);
        setTooltip(tooltip);
        setOn(false);
    }

    // Changes the color and the tooltip. The old class is removed first, so the two never mix.
    public void setOn(boolean on) {
        getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER);
        getStyleClass().add(on ? Styles.DANGER : Styles.SUCCESS);
        String text = on ? onText : offText;
        tooltip.setText(text);
        setAccessibleText(text);
    }
}
