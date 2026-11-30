package server.control;

/**
 * What the server reports to whoever shows it: the log and the clients that connect and leave.
 * It is an interface and not the screen class itself, so server.control does not depend on
 * server.boundary: the monitor screen implements it and registers with CrisisSyncServer.setEvents().
 */
public interface ServerEvents {
    // A new log line, already with the time in front.
    void log(String line);

    // A client connected. clientId is a running number (1, 2, 3, ...), so two clients
    // on the same computer, with the same IP, can still be told apart.
    void clientConnected(int clientId, String ip, String hostName);

    // That client's connection closed or broke.
    void clientDisconnected(int clientId);
}
