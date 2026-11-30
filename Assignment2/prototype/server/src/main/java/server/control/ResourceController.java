package server.control;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.Resource;
import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;
import ocsf.server.ConnectionToClient;
import server.dao.ResourceDAO;
import server.dao.TransactionManager;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles equipment requests: reading the list and changing an item's status.
 * Every request runs in its own transaction, so the row lock in MySQL decides
 * which client wins when several clients change the same item at once.
 */
public class ResourceController extends ServerController {
    // MySQL error code for "Lock wait timeout exceeded".
    private static final int LOCK_WAIT_TIMEOUT = 1205;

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
        return switch (request.getType()) {
            case GetEquipment -> getEquipmentList(request, client);
            case UpdateEquipmentStatus -> updateEquipmentStatus(request, client);
            default -> Response.error(request, "Unknown request type: " + request.getType());
        };
    }

    // READ: returns all equipment rows, or only the rows with one status
    // when the request has a status parameter (the filter in the client screen).
    public Response getEquipmentList(Request request, ConnectionToClient client) {
        EquipmentStatus filter = request.getParameter(Request.PARAM_STATUS) instanceof EquipmentStatus s ? s : null;
        String query = filter == null
                ? "SELECT * FROM Equipment"
                : "SELECT * FROM Equipment WHERE status = '" + filter + "'";
        String who = server.describe(client);

        TransactionManager tx = newTransaction();
        try {
            tx.begin();
            ResourceDAO dao = tx.getResourceDAO();
            List<Equipment> equipment = filter == null ? dao.findEquipment() : dao.findEquipment(filter);
            tx.commit();
            server.log("READ " + who + ": " + query + " -> " + equipment.size() + " rows");
            // ArrayList, because the payload must be Serializable.
            return Response.ok(request, new ArrayList<>(equipment));
        } catch (SQLException e) {
            server.log("READ FAILED " + who + ": " + e.getMessage());
            return Response.error(request, "Database error: " + e.getMessage());
        } finally {
            // Closes the connection if the transaction did not end above. Does nothing after commit().
            rollbackQuietly(tx);
        }
    }

    // WRITE: changes the status and station of one item. Only one client can win a race for the same item.
    public Response updateEquipmentStatus(Request request, ConnectionToClient client) {
        // 1. Read and check the parameters the client sent.
        if (!(request.getParameter(Request.PARAM_EQUIPMENT_ID) instanceof Integer equipmentId)
                || !(request.getParameter(Request.PARAM_STATUS) instanceof EquipmentStatus newStatus)
                || !(request.getParameter(Request.PARAM_STATION_ID) instanceof Integer stationId)
                || !(request.getParameter(Request.PARAM_VERSION) instanceof Integer clientVersion)) {
            return Response.error(request, "Missing or invalid parameters");
        }
        if (stationId <= 0) {
            return Response.error(request, "Station must be a positive number");
        }
        String who = server.describe(client);
        String change = "item " + equipmentId + " -> " + newStatus + ", station " + stationId;
        server.log("REQUEST " + who + ": " + change + " (saw version " + clientVersion + ")");

        TransactionManager tx = newTransaction();
        try {
            // 2. Start the transaction and lock the row. Other clients wait on this line.
            tx.begin();
            ResourceDAO dao = tx.getResourceDAO();
            List<Resource> locked = dao.lockResources(List.of(equipmentId));
            if (locked.isEmpty()) {
                tx.rollback();
                return Response.error(request, "Item " + equipmentId + " does not exist");
            }
            Equipment current = (Equipment) locked.get(0);
            server.log("LOCK " + who + ": acquired the lock on item " + equipmentId);

            // 3. Someone else changed the item after this client read it.
            // Each log line below is written while this client still holds the lock,
            // so the log shows the clients strictly in the order MySQL served them.
            if (current.getVersion() != clientVersion) {
                server.log("BLOCKED " + who + ": " + change + " - item is at version "
                        + current.getVersion() + ", client saw " + clientVersion);
                tx.rollback();
                return Response.conflict(request, "Item " + equipmentId + " was just changed by another station.");
            }

            // 4. Only an Available item can be reserved.
            if (newStatus == EquipmentStatus.Reserved && !current.isAvailable()) {
                server.log("BLOCKED " + who + ": " + change + " - item is " + current.getStatus());
                tx.rollback();
                return Response.conflict(request,
                        "Item " + equipmentId + " is " + current.getStatus() + " and cannot be reserved.");
            }

            // 5. Save. The version condition inside the UPDATE is a second guard.
            if (!dao.updateStatus(current.withStatus(newStatus, stationId))) {
                server.log("BLOCKED " + who + ": " + change + " - the UPDATE matched no row");
                tx.rollback();
                return Response.conflict(request, "Item " + equipmentId + " was just changed by another station.");
            }
            server.log("WON " + who + ": " + change + " - UPDATE done, version "
                    + clientVersion + " -> " + (clientVersion + 1) + ", committing");
            tx.commit();

            // 6. Only after the commit: tell every client to refresh.
            broadcastChange(new UpdateMessage(List.of(equipmentId), LocalDateTime.now()));
            return Response.ok(request, null);

        } catch (SQLException e) {
            if (e.getErrorCode() == LOCK_WAIT_TIMEOUT) {
                server.log("BLOCKED " + who + ": " + change + " - waited too long for the lock");
                return Response.conflict(request, "Item " + equipmentId + " is busy. Try again.");
            }
            server.log("UPDATE FAILED " + who + ": " + e.getMessage());
            return Response.error(request, "Database error: " + e.getMessage());
        } finally {
            // Whatever happened above, the lock is released and the connection is closed.
            // After commit() or rollback() this does nothing.
            rollbackQuietly(tx);
        }
    }

    // A new TransactionManager for every request: each client thread gets its own connection.
    private TransactionManager newTransaction() {
        return new TransactionManager(dbUrl, dbUser, dbPassword);
    }

    // Used in finally: a second error here would only hide the first one.
    private void rollbackQuietly(TransactionManager tx) {
        try {
            tx.rollback();
        } catch (SQLException ignored) {
        }
    }
}
