package server.control;

import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;
import ocsf.server.AbstractServer;
import ocsf.server.ConnectionToClient;

import java.io.IOException;
import java.net.InetAddress;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

import static server.control.LogTags.BROADCAST;
import static server.control.LogTags.CONNECTED;
import static server.control.LogTags.DISCONNECTED;
import static server.control.LogTags.ERROR;
import static server.control.LogTags.FAILED;
import static server.control.LogTags.IGNORED;

/**
 * The OCSF server. Receives requests, passes them to the controller,
 * sends each client its answer, and tells all clients when data changes.
 */
public class CrisisSyncServer extends AbstractServer {
    // Keys for the values saved on each connection with setInfo().
    private static final String INFO_IP = "ip";
    private static final String INFO_ID = "id";
    private static final String INFO_HOST = "host";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    // Every new connection gets the next number: 1, 2, 3, ...
    // AtomicInteger, because clients connect on different threads and must never get the same number.
    private final AtomicInteger nextClientId = new AtomicInteger(1);
    // Who hears about log lines and connections (the monitor screen). null = no screen, print to the console.
    // volatile, because the screen sets it on the JavaFX thread and client threads read it.
    private volatile ServerEvents events;

    // Handles every request. Set it with setController() before calling listen().
    private ServerController controller;

    public CrisisSyncServer(int port) {
        super(port);
    }

    public void setController(ServerController controller) {
        this.controller = controller;
    }

    // Called by the monitor screen to receive the log and the connection events.
    public void setEvents(ServerEvents events) {
        this.events = events;
    }

    // Called by OCSF on the client's own thread, so several clients are handled at the same time.
    // Not synchronized on purpose: the row lock in MySQL decides who wins, not Java.
    @Override
    protected void handleMessageFromClient(Object msg, ConnectionToClient client) {
        if (!(msg instanceof Request request)) {
            log(IGNORED + " unknown message from " + describe(client) + ": " + msg);
            return;
        }

        Response response;
        if (controller == null) {
            response = Response.error(request, "Server is not ready");
        } else {
            try {
                response = controller.handleRequest(request, client);
            } catch (RuntimeException e) {
                // A bug in one request must not close the client's connection.
                log(ERROR + " handling " + request.getType() + " from " + describe(client) + ": " + e);
                response = Response.error(request, "Server error: " + e.getMessage());
            }
        }
        send(client, response);
    }

    @Override
    protected void clientConnected(ConnectionToClient client) {
        // Save the address now: after the connection closes it can no longer be read.
        int id = nextClientId.getAndIncrement();
        InetAddress address = client.getInetAddress();
        client.setInfo(INFO_ID, id);
        client.setInfo(INFO_IP, address.getHostAddress());
        client.setInfo(INFO_HOST, address.getHostName());
        log(CONNECTED + " " + describe(client));
        if (events != null) {
            events.clientConnected(id, address.getHostAddress(), address.getHostName());
        }
    }

    // Tells the listener that this client left. Used by both disconnect methods below.
    private void reportDisconnected(ConnectionToClient client) {
        if (events != null && client.getInfo(INFO_ID) instanceof Integer id) {
            events.clientDisconnected(id);
        }
    }

    // The client closed the connection in an orderly way.
    @Override
    protected void clientDisconnected(ConnectionToClient client) {
        log(DISCONNECTED + " " + describe(client));
        reportDisconnected(client);
    }

    // The connection broke. Closing the client window usually arrives here.
    @Override
    protected void clientException(ConnectionToClient client, Throwable exception) {
        log(DISCONNECTED + " " + describe(client) + " (" + exception.getClass().getSimpleName() + ")");
        reportDisconnected(client);
    }

    @Override
    protected void serverStarted() {
        log("Server listening on port " + getPort());
    }

    @Override
    protected void serverStopped() {
        log("Server stopped listening");
    }

    // Sends the change to every connected client, so all screens refresh by themselves.
    public void broadcastUpdate(UpdateMessage update) {
        sendToAllClients(update);
        log(BROADCAST + " update of " + update.getChangedResourceIds() + " to " + getNumberOfClients() + " clients");
    }

    // If one client can't be reached, log it and keep serving the others.
    private void send(ConnectionToClient client, Response response) {
        try {
            client.sendToClient(response);
        } catch (IOException e) {
            log("SEND " + FAILED + " to " + describe(client) + ": " + e.getMessage());
        }
    }

    // For example "Client #2 10.0.0.12 (LAB-PC-07)". Uses the saved values, so it also works after a disconnect.
    // client is null when the server itself makes the call (for example the startup check).
    String describe(ConnectionToClient client) {
        if (client == null) {
            return "server";
        }
        return "Client #" + client.getInfo(INFO_ID) + " " + client.getInfo(INFO_IP)
                + " (" + client.getInfo(INFO_HOST) + ")";
    }

    // The client's running number (1, 2, 3, ...), or 0 for the server itself (client is null).
    int clientId(ConnectionToClient client) {
        return client != null && client.getInfo(INFO_ID) instanceof Integer id ? id : 0;
    }

    // Tells the listener how one try to change an item ended. Without a listener it is already in the log.
    void reportAttempt(LockAttempt attempt) {
        if (events != null) {
            events.lockAttemptFinished(attempt);
        }
    }

    // Adds the time and sends the line to the listener, or to the console when there is no listener.
    void log(String text) {
        String line = LocalTime.now().format(TIME) + " " + text;
        if (events != null) {
            events.log(line);
        } else {
            System.out.println(line);
        }
    }
}
