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

/**
 * The OCSF server. Receives requests, passes them to the controller,
 * sends each client its answer, and tells all clients when data changes.
 */
public class CrisisSyncServer extends AbstractServer {
    // Keys for the values saved on each connection with setInfo().
    private static final String INFO_IP = "ip";
    private static final String INFO_HOST = "host";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    // Handles every request. Set it with setController() before calling listen().
    private ServerController controller;

    public CrisisSyncServer(int port) {
        super(port);
    }

    public void setController(ServerController controller) {
        this.controller = controller;
    }

    // Called by OCSF on the client's own thread, so several clients are handled at the same time.
    // Not synchronized on purpose: the row lock in MySQL decides who wins, not Java.
    @Override
    protected void handleMessageFromClient(Object msg, ConnectionToClient client) {
        if (!(msg instanceof Request request)) {
            log("IGNORED unknown message from " + describe(client) + ": " + msg);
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
                log("ERROR handling " + request.getType() + " from " + describe(client) + ": " + e);
                response = Response.error(request, "Server error: " + e.getMessage());
            }
        }
        send(client, response);
    }

    @Override
    protected void clientConnected(ConnectionToClient client) {
        // Save the address now: after the connection closes it can no longer be read.
        InetAddress address = client.getInetAddress();
        client.setInfo(INFO_IP, address.getHostAddress());
        client.setInfo(INFO_HOST, address.getHostName());
        log("CONNECTED " + describe(client));
    }

    // The client closed the connection in an orderly way.
    @Override
    protected void clientDisconnected(ConnectionToClient client) {
        log("DISCONNECTED " + describe(client));
    }

    // The connection broke. Closing the client window usually arrives here.
    @Override
    protected void clientException(ConnectionToClient client, Throwable exception) {
        log("DISCONNECTED " + describe(client) + " (" + exception.getClass().getSimpleName() + ")");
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
        log("BROADCAST update of " + update.getChangedResourceIds() + " to " + getNumberOfClients() + " clients");
    }

    // If one client can't be reached, log it and keep serving the others.
    private void send(ConnectionToClient client, Response response) {
        try {
            client.sendToClient(response);
        } catch (IOException e) {
            log("SEND FAILED to " + describe(client) + ": " + e.getMessage());
        }
    }

    // For example "10.0.0.12 (LAB-PC-07)". Uses the saved values, so it also works after a disconnect.
    // client is null when the server itself makes the call (for example the startup check).
    String describe(ConnectionToClient client) {
        if (client == null) {
            return "server";
        }
        return client.getInfo(INFO_IP) + " (" + client.getInfo(INFO_HOST) + ")";
    }

    // Prints to the console for now. In step 6 the lines go to the server screen instead.
    void log(String line) {
        System.out.println(LocalTime.now().format(TIME) + " " + line);
    }
}