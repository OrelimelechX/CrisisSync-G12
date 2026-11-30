package server.boundary;

import server.control.LogTags;

/**
 * One row in the clients table of the monitor screen.
 * A record: Java creates the constructor and the getters (id(), ip(), ...) by itself.
 * Rows never change; to change a status the screen puts a new row in the same place.
 */
public record ClientRow(int id, String ip, String hostName, String status) {
    // The same words the server writes in its log.
    public static final String CONNECTED = LogTags.CONNECTED;
    public static final String DISCONNECTED = LogTags.DISCONNECTED;

    // The same client, with a new status.
    public ClientRow withStatus(String newStatus) {
        return new ClientRow(id, ip, hostName, newStatus);
    }
}