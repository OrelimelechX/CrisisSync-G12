package client.control;

import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;

import java.io.IOException;
import java.util.Map;

/**
 * Base class for all client controllers.
 * Controllers talk to the server, screens talk only to controllers.
 */
public abstract class ClientController {
    // The connection to the server, shared by all controllers.
    protected final CrisisSyncClient client;

    protected ClientController(CrisisSyncClient client) {
        this.client = client;
    }

    // Called when the server answers a request. Each controller decides what to do with it.
    public abstract void handleResponse(Response response);

    // Called when the server says that data changed (sent to all clients).
    public void handleUpdate(UpdateMessage update) {
        // Default: do nothing. Controllers that need live updates override this.
    }

    // Builds a request and sends it. The answer arrives later in handleResponse().
    protected void send(MessageType type, Map<String, Object> parameters) throws IOException {
        client.sendRequest(new Request(type, parameters));
    }
}
