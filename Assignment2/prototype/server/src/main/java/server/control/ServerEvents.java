package server.control;

/**
 * What the server reports to whoever shows it: the log, the clients that connect and leave,
 * and how each try to change an item ended.
 * It is an interface and not the screen class itself, so server.control does not depend on
 * server.boundary: the monitor screen implements it and registers with CrisisSyncServer.setEvents().
 * The server calls these methods on the client's own thread, not on the JavaFX thread.
 */
public interface ServerEvents {
    // A new log line, already with the time in front.
    void log(String line);

    // A client connected. clientId is a running number (1, 2, 3, ...), so two clients
    // on the same computer, with the same IP, can still be told apart.
    void clientConnected(int clientId, String ip, String hostName);

    // That client's connection closed or broke.
    void clientDisconnected(int clientId);

    // A try to change an item ended: it won, or it was blocked by another client.
    void lockAttemptFinished(LockAttempt attempt);
}
