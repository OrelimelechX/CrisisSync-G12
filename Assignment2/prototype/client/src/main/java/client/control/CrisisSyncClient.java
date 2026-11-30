package client.control;

import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;
import ocsf.client.AbstractClient;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The connection to the server. Sends requests and passes everything
 * the server sends to the registered controllers.
 */
public class CrisisSyncClient extends AbstractClient {
    // Safe when the OCSF thread reads the list while the screen adds a controller.
    private final List<ClientController> controllers = new CopyOnWriteArrayList<>();
    // Code the screen gives us, to run when the connection to the server is lost.
    private Runnable onConnectionLost;

    public CrisisSyncClient(String host, int port) {
        super(host, port);
    }

    // A controller registers here to receive the server's messages.
    public void registerController(ClientController controller) {
        controllers.add(controller);
    }

    // Sends one request to the server.
    public void sendRequest(Request request) throws IOException {
        sendToServer(request);
    }

    // The screen calls this once, for example to go back to the login screen.
    public void setOnConnectionLost(Runnable onConnectionLost) {
        this.onConnectionLost = onConnectionLost;
    }

    // Called by OCSF on its own thread for every message from the server.
    // Every controller gets the message and handles only the types it cares about.
    @Override
    protected void handleMessageFromServer(Object msg) {
        if (msg instanceof Response response) {
            // An answer to a request this client sent.
            for (ClientController c : controllers) {
                c.handleResponse(response);
            }
        } else if (msg instanceof UpdateMessage update) {
            // Data changed on the server (sent to all clients).
            for (ClientController c : controllers) {
                c.handleUpdate(update);
            }
        }
    }

    // Called by OCSF when the connection closes in an orderly way.
    @Override
    protected void connectionClosed() {
        if (onConnectionLost != null) {
            onConnectionLost.run();
        }
    }

    // Called by OCSF when the connection breaks (for example, the server stopped).
    @Override
    protected void connectionException(Exception exception) {
        // Print the reason first, so it shows in the console even when no screen is set.
        System.out.println("Connection lost: " + exception.getMessage());
        if (onConnectionLost != null) {
            onConnectionLost.run();
        }
    }
}