package server.boundary;

import server.control.LogTags;

import java.util.regex.Pattern;

/**
 * One log line, split once into its parts when it arrives, so the list does not split it again
 * every time it scrolls. For example "14:06:01.112 WON Client #1 ..." becomes
 * time "14:06:01.112", tag "WON", text "Client #1 ...".
 *
 * @param time the time the server wrote, or "" when the line has none
 * @param tag  the tag (a word from LogTags), or null when the line has no tag
 * @param text the rest of the line
 */
record LogEntry(String time, String tag, String text) {
    // A log line starts with the time the server wrote, for example 14:06:01.112.
    private static final Pattern TIME = Pattern.compile("\\d\\d:\\d\\d:\\d\\d\\.\\d{3}");

    static LogEntry parse(String line) {
        String[] parts = line.split(" ", 3);
        if (parts.length < 2 || !TIME.matcher(parts[0]).matches()) {
            return new LogEntry("", null, line);
        }
        String afterTime = line.substring(parts[0].length() + 1);
        if (MonitorStyles.logTone(parts[1]) == null) {
            // Not a tag, for example "Server listening on port 5555".
            return new LogEntry(parts[0], null, afterTime);
        }
        return new LogEntry(parts[0], parts[1], parts.length == 3 ? parts[2] : "");
    }

    // True for a line that reports a failure, for example "READ FAILED ...". It is shown in red.
    boolean failed() {
        return text.contains(LogTags.FAILED);
    }
}
