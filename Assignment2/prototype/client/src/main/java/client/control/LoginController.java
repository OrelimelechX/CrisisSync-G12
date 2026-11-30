package client.control;

import common.protocol.Response;

import java.io.IOException;

/**
 * Connects the client to the server and disconnects it.
 */
public class LoginController extends ClientController {
    public LoginController(CrisisSyncClient client) {
        super(client);
    }

    // The screen calls this with the address and port the user typed (never a fixed localhost).
    // Returns true if the connection opened, false if it failed (wrong address, server down).
    public boolean connect(String host, int port) {
        try {
            client.setHost(host);
            client.setPort(port);
            client.openConnection();
            return true;
        } catch (IOException e) {
            System.out.println("Failed to connect: " + e.getMessage());
            return false;
        }
    }

    // Closes the connection. OCSF then calls connectionClosed(), which tells the screen.
    public void logout() {
        try {
            client.closeConnection();
        } catch (IOException e) {
            System.out.println("Failed to disconnect: " + e.getMessage());
        }
    }

    // The login controller only connects and disconnects. It sends no requests in this prototype,
    // so no response reaches it.
    @Override
    public void handleResponse(Response response) {
    }
}
