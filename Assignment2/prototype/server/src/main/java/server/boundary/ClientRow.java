package server.boundary;

/**
 * One row in the clients table of the monitor screen.
 * A record: Java creates the constructor and the getters (id(), ip(), ...) by itself.
 * Rows never change; to change a status the screen puts a new row in the same place.
 */
public record ClientRow(int id, String ip, String hostName, String status) {
    public static final String CONNECTED = "CONNECTED";
    public static final String DISCONNECTED = "DISCONNECTED";

    // The same client, with a new status.
    public ClientRow withStatus(String newStatus) {
        return new ClientRow(id, ip, hostName, newStatus);
    }
}