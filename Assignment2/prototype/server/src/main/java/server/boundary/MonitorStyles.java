package server.boundary;

import common.ui.Tone;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import static server.control.LogTags.BLOCKED;
import static server.control.LogTags.BROADCAST;
import static server.control.LogTags.CONNECTED;
import static server.control.LogTags.DISCONNECTED;
import static server.control.LogTags.ERROR;
import static server.control.LogTags.HOLD;
import static server.control.LogTags.IGNORED;
import static server.control.LogTags.LOCK;
import static server.control.LogTags.READ;
import static server.control.LogTags.REJECTED;
import static server.control.LogTags.REQUEST;
import static server.control.LogTags.WON;

/**
 * What only the server screen needs to know about its look: which log tag gets which color,
 * and the fixed-width font of the log and the address.
 * Everything both screens share (badges, icons, titles, the light / dark switch) is in common.ui.
 * Colors come only from the theme (Tone), so they change with the light / dark switch.
 */
final class MonitorStyles {
    // In the log every letter has the same width, so the times stay in a straight column.
    private static final String MONO_FONT = "Consolas";

    private MonitorStyles() {
    }

    // The badge color of a log tag, or null when the word is not a tag (then no badge is drawn).
    static Tone logTone(String tag) {
        if (tag == null) {
            return null;
        }
        return switch (tag) {
            case WON -> Tone.SUCCESS;
            case BLOCKED, ERROR -> Tone.DANGER;
            case LOCK, HOLD, REJECTED -> Tone.WARNING;
            case CONNECTED, BROADCAST -> Tone.ACCENT;
            case DISCONNECTED, READ, REQUEST, IGNORED -> Tone.NEUTRAL;
            default -> null;
        };
    }

    // The fixed-width font, for the log and for the address clients type.
    static Font mono(double size) {
        return Font.font(MONO_FONT, size);
    }

    static Font monoBold(double size) {
        return Font.font(MONO_FONT, FontWeight.BOLD, size);
    }
}
