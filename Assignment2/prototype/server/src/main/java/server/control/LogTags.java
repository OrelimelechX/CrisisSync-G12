package server.control;

/**
 * The first word of every server log line. The server and the controllers write these words,
 * and the monitor screen colors the lines by them, so both sides must use the same spelling.
 * Keeping them here, in one place, makes a typo impossible.
 */
public final class LogTags {
    // Connections
    public static final String CONNECTED = "CONNECTED";
    public static final String DISCONNECTED = "DISCONNECTED";

    // Requests and the race for the row lock
    public static final String READ = "READ";
    public static final String REQUEST = "REQUEST";
    public static final String LOCK = "LOCK";
    public static final String HOLD = "HOLD";
    public static final String WON = "WON";
    public static final String BLOCKED = "BLOCKED";
    public static final String BROADCAST = "BROADCAST";
    // A change the rules do not allow (for example reserving an item that is out of service).
    // Not part of a race: nobody else changed the item.
    public static final String REJECTED = "REJECTED";

    // Problems
    public static final String FAILED = "FAILED";
    public static final String ERROR = "ERROR";
    public static final String IGNORED = "IGNORED";

    // Only constants: nobody creates a LogTags object.
    private LogTags() {
    }
}
