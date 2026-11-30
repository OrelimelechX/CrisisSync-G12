package server.control;

import java.io.IOException;

public class ServerMain {
    private static final int DEFAULT_PORT = 5555;

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number: " + args[0]);
                System.exit(1);
            }
        }

        CrisisSyncServer server = new CrisisSyncServer(port);

        try {
            server.listen();
        } catch (IOException e) {
            System.err.println("Could not start the server on port " + port
                    + ". Is it already running? " + e.getMessage());
            System.exit(1);
        }
    }
}
