package server.control;

import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Temporary entry point: starts the server without a screen.
 * Step 6 replaces it with ServerMonitorScreen.
 */
public class ServerMain {
    private static final int DEFAULT_PORT = 5555;
    private static final String DB_URL = "jdbc:mysql://localhost:3306/crisissync_proto";
    private static final String DB_USER = "root";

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

        // The password is typed when the server starts. It is never written in the code.
        System.out.print("MySQL password for " + DB_USER + ": ");
        String dbPassword = new Scanner(System.in).nextLine();

        CrisisSyncServer server = new CrisisSyncServer(port);
        ResourceController controller = new ResourceController(server, DB_URL, DB_USER, dbPassword);
        server.setController(controller);

        // Temporary check: read the list once before any client connects.
        Response check = controller.getEquipmentList(new Request(MessageType.GetEquipment), null);
        if (!check.isSuccess()) {
            System.err.println("Cannot read from MySQL: " + check.getErrorMessage());
            System.exit(1);
        }
        ((List<?>) check.getPayload()).forEach(System.out::println);

        try {
            // Starts a new thread that waits for clients. main() ends, but that thread keeps the program running.
            server.listen();
        } catch (IOException e) {
            System.err.println("Could not start the server on port " + port
                    + ". Is it already running? " + e.getMessage());
            System.exit(1);
        }
    }
}