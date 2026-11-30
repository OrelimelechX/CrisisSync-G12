package server.control;

import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;
import ocsf.server.ConnectionToClient;

/**
 * Base class for all server controllers.
 */
public abstract class ServerController {
    protected final CrisisSyncServer server;

    protected ServerController(CrisisSyncServer server) {
        this.server = server;
    }

    public abstract Response handleRequest(Request request, ConnectionToClient client);

    protected void broadcastChange(UpdateMessage update) {
        server.broadcastUpdate(update);
    }
}