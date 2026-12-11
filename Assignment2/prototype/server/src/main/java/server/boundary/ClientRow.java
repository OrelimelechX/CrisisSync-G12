package server.boundary;

import server.control.LogTags;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * One client in the clients list of the monitor screen.
 * A record: Java creates the constructor and the getters (id(), ip(), ...) by itself.
 * Rows never change; to change a status the screen puts a new row in the same place.
 */
public record ClientRow(int id, String ip, String hostName, String status, String since) {
    // The same words the server writes in its log.
    public static final String CONNECTED = LogTags.CONNECTED;
    public static final String DISCONNECTED = LogTags.DISCONNECTED;
    // Clock time of the last change in the row, for example 14:03:22.
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    // A row for a client that just connected.
    public static ClientRow connected(int id, String ip, String hostName) {
        return new ClientRow(id, ip, hostName, CONNECTED, now());
    }

    // The same client, with a new status from now on.
    public ClientRow withStatus(String newStatus) {
        return new ClientRow(id, ip, hostName, newStatus, now());
    }

    public boolean isConnected() {
        return CONNECTED.equals(status);
    }

    // How the screens name this client, for example "#2 FIELD-LAPTOP".
    public String displayName() {
        return "#" + id + " " + hostName;
    }

    // The clock time right now, as "since" shows it.
    private static String now() {
        return LocalTime.now().format(TIME);
    }
}
