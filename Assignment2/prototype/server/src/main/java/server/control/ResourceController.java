package server.control;

import common.entity.Equipment;
import common.protocol.Request;
import common.protocol.Response;
import ocsf.server.ConnectionToClient;
import server.dao.TransactionManager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles equipment requests: reading the list and changing an item's status.
 */
public class ResourceController extends ServerController {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;

    public ResourceController(CrisisSyncServer server, String dbUrl, String dbUser, String dbPassword) {
        super(server);
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    // Sends each request type to its own method.
    @Override
    public Response handleRequest(Request request, ConnectionToClient client) {
        return switch(request.getType()) {
            case GetEquipment -> getEquipmentList(request, client);
            case UpdateEquipmentStatus -> Response.error(request, "Not implemented yet");
            default -> Response.error(request, "Unknown request type: " + request.getType());
        };
    }

    // READ: returns all equipment rows.
    public Response getEquipmentList(Request request, ConnectionToClient client) {
        TransactionManager tx = newTransaction();
        try {
            tx.begin();
            List<Equipment> equipment = tx.getResourceDAO().findEquipment();
            tx.commit();
            server.log("READ " + equipment.size() + " rows for " + server.describe(client));
            // ArrayList, because the payload must be Serializable.
            return Response.ok(request, new ArrayList<>(equipment));
        } catch (SQLException e) {
            rollbackQuietly(tx);
            server.log("READ FAILED for " + server.describe(client) + ": " + e.getMessage());
            return Response.error(request, "Database error: " + e.getMessage());
        }
    }

    // A new TransactionManager for every request: each client thread gets its own connection.
    private TransactionManager newTransaction() {
        return new TransactionManager(dbUrl, dbUser, dbPassword);
    }

    // We are already handling an error, so a second error here is only noise.
    private void rollbackQuietly(TransactionManager tx) {
        try {
            tx.rollback();
        } catch (SQLException ignored) {
        }
    }
}
