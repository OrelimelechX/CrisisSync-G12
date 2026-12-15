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

import static server.control.LogTags.BLOCKED;
import static server.control.LogTags.FAILED;
import static server.control.LogTags.HOLD;
import static server.control.LogTags.LOCK;
import static server.control.LogTags.READ;
import static server.control.LogTags.REJECTED;
import static server.control.LogTags.REQUEST;
import static server.control.LogTags.WON;

/**
 * Handles equipment requests: reading the list and changing an item's status.
 * Every request runs in its own transaction, so the row lock in MySQL decides
 * which client wins when several clients change the same item at once.
 */
public class ResourceController extends ServerController {
    // MySQL error code for "Lock wait timeout exceeded".
    private static final int LOCK_WAIT_TIMEOUT = 1205;
    // Upper limit for the demo hold, below MySQL's 5 second lock wait timeout.
    public static final int MAX_LOCK_HOLD_MILLIS = 4000;

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    // Demo only: how long the winner keeps the lock before saving. 0 = no wait.
    // volatile: set by the screen's thread, read by the client threads.
    private volatile int lockHoldMillis = 0;

    public ResourceController(CrisisSyncServer server, String dbUrl, String dbUser, String dbPassword) {
        super(server);
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    // Called by the "Lock hold" tile in the server screen. Keeps the value between 0 and 4000.
    public void setLockHoldMillis(int millis) {
        this.lockHoldMillis = Math.max(0, Math.min(millis, MAX_LOCK_HOLD_MILLIS));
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
            server.log(READ + " " + who + ": " + query + " -> " + equipment.size() + " rows");
            // ArrayList, because the payload must be Serializable.
            return Response.ok(request, new ArrayList<>(equipment));
        } catch (SQLException e) {
            server.log(READ + " " + FAILED + " " + who + ": " + e.getMessage());
            return Response.error(request, "Database error: " + e.getMessage());
        } finally {
            // Closes the connection if the transaction did not end above. Does nothing after commit().
            rollbackQuietly(tx);
        }
    }

    // WRITE: changes the status and station of one item. Only one client can win a race for the same item.
    public Response updateEquipmentStatus(Request request, ConnectionToClient client) {
        // 1. Read and check the parameters the client sent. Every request gets a REQUEST line in the log,
        //    and every request that is turned down here gets a REJECTED line with the reason.
        String who = server.describe(client);
        if (!(request.getParameter(Request.PARAM_EQUIPMENT_ID) instanceof Integer equipmentId)
                || !(request.getParameter(Request.PARAM_STATUS) instanceof EquipmentStatus newStatus)
                || !(request.getParameter(Request.PARAM_STATION_ID) instanceof Integer stationId)
                || !(request.getParameter(Request.PARAM_VERSION) instanceof Integer clientVersion)) {
            server.log(REQUEST + " " + who + ": update with missing or invalid parameters");
            server.log(REJECTED + " " + who + ": missing or invalid parameters");
            return Response.error(request, "Missing or invalid parameters");
        }
        String change = "item " + equipmentId + " -> " + newStatus + ", station " + stationId;
        server.log(REQUEST + " " + who + ": " + change + " (saw version " + clientVersion + ")");
        if (stationId <= 0) {
            server.log(REJECTED + " " + who + ": " + change + " - the station must be a positive number");
            return Response.error(request, "Station must be a positive number");
        }

        TransactionManager tx = newTransaction();
        // When this client started to wait for the row lock. Shown in the conflict cards of the server screen.
        long lockStart = System.nanoTime();
        try {
            // 2. Start the transaction and lock the row. Other clients wait on this line.
            tx.begin();
            ResourceDAO dao = tx.getResourceDAO();
            lockStart = System.nanoTime();
            List<Resource> locked = dao.lockResources(List.of(equipmentId));
            long waitedMillis = millisSince(lockStart);
            if (locked.isEmpty()) {
                server.log(REJECTED + " " + who + ": " + change + " - item " + equipmentId + " does not exist");
                tx.rollback();
                return Response.error(request, "Item " + equipmentId + " does not exist");
            }
            Equipment current = (Equipment) locked.get(0);
            server.log(LOCK + " " + who + ": acquired the lock on item " + equipmentId);

            // 3. Someone else changed the item after this client read it: this client lost the race.
            if (current.getVersion() != clientVersion) {
                reportAttempt(client, equipmentId, clientVersion, AttemptResult.BLOCKED_VERSION,
                        waitedMillis, "now v" + current.getVersion());
                return blocked(tx, request, who + ": " + change + " - item is at version "
                        + current.getVersion() + ", client saw " + clientVersion, changedByOther(equipmentId));
            }

            // 4. The rules. The version is the one the client saw, so nobody raced it:
            //    a forbidden change is rejected, it is not a lost race.
            String rejection = rejectionReason(current, newStatus);
            if (rejection != null) {
                server.log(REJECTED + " " + who + ": " + change + " - " + rejection);
                tx.rollback();
                return Response.error(request, rejection);
            }

            // Demo only: the winner keeps the lock a little longer before saving.
            holdLockForDemo(who, equipmentId);

            // 5. Save. The version condition inside the UPDATE is a second guard.
            if (!dao.updateStatus(current.withStatus(newStatus, stationId))) {
                reportAttempt(client, equipmentId, clientVersion, AttemptResult.BLOCKED_VERSION,
                        waitedMillis, "row changed");
                return blocked(tx, request, who + ": " + change + " - the UPDATE matched no row",
                        changedByOther(equipmentId));
            }
            server.log(WON + " " + who + ": " + change + " - UPDATE done, version "
                    + clientVersion + " -> " + (clientVersion + 1) + ", committing");
            tx.commit();
            reportAttempt(client, equipmentId, clientVersion, AttemptResult.WON,
                    waitedMillis, "v" + clientVersion + " → v" + (clientVersion + 1));

            // 6. Only after the commit: tell every client to refresh.
            broadcastChange(new UpdateMessage(List.of(equipmentId), LocalDateTime.now()));
            return Response.ok(request, null);

        } catch (SQLException e) {
            if (e.getErrorCode() == LOCK_WAIT_TIMEOUT) {
                long waitedMillis = millisSince(lockStart);
                server.log(BLOCKED + " " + who + ": " + change + " - waited too long for the lock");
                reportAttempt(client, equipmentId, clientVersion, AttemptResult.BLOCKED_TIMEOUT,
                        waitedMillis, String.format("waited %.1f s for the lock", waitedMillis / 1000.0));
                return Response.conflict(request, "Item " + equipmentId + " is busy. Try again.");
            }
            server.log("UPDATE " + FAILED + " " + who + ": " + e.getMessage());
            return Response.error(request, "Database error: " + e.getMessage());
        } finally {
            // Whatever happened above, the lock is released and the connection is closed.
            // After commit() or rollback() this does nothing.
            rollbackQuietly(tx);
        }
    }

    // Why the rules forbid this change, or null when it is allowed.
    // The text goes to the user as is, so it names the item and its status (FR-RES-07).
    private static String rejectionReason(Equipment current, EquipmentStatus newStatus) {
        String item = "Item " + current.getResourceId();
        if (newStatus == EquipmentStatus.Reserved && current.getStatus() == EquipmentStatus.Reserved) {
            return item + " is already reserved.";
        }
        // Only an Available item can be reserved.
        if (newStatus == EquipmentStatus.Reserved && !current.isAvailable()) {
            return item + " is " + current.getStatus().displayName().toLowerCase() + " and cannot be reserved.";
        }
        // UC-10 2a: a fault in a reserved item is reported from its task, not by marking it here.
        if (newStatus == EquipmentStatus.OutOfService && current.getStatus() == EquipmentStatus.Reserved) {
            return item + " is reserved for a task. Report the fault from the task.";
        }
        return null;
    }

    // One client lost the race. The log line is written while the lock is still held,
    // so the log shows the clients in the order MySQL served them. Then the lock is released.
    private Response blocked(TransactionManager tx, Request request, String details, String message)
            throws SQLException {
        server.log(BLOCKED + " " + details);
        tx.rollback();
        return Response.conflict(request, message);
    }

    // Tells the server screen how this client's try ended, for its conflict cards.
    private void reportAttempt(ConnectionToClient client, int equipmentId, int sawVersion,
                               AttemptResult result, long waitedMillis, String detail) {
        server.reportAttempt(new LockAttempt(server.clientId(client), equipmentId, sawVersion, result,
                waitedMillis, System.currentTimeMillis(), detail));
    }

    // The message a client gets when another station changed the item first.
    private static String changedByOther(int equipmentId) {
        return "Item " + equipmentId + " was just changed by another station.";
    }

    private static long millisSince(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    // A new TransactionManager for every request: each client thread gets its own connection.
    private TransactionManager newTransaction() {
        return new TransactionManager(dbUrl, dbUser, dbPassword);
    }

    // Sleeps while this client holds the row lock, so the log shows the others waiting.
    private void holdLockForDemo(String who, int equipmentId) {
        int millis = lockHoldMillis;
        if (millis <= 0) {
            return;
        }
        server.log(HOLD + " " + who + ": keeping the lock on item " + equipmentId + " for " + millis + " ms");
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Used in finally: a second error here would only hide the first one.
    private void rollbackQuietly(TransactionManager tx) {
        try {
            tx.rollback();
        } catch (SQLException ignored) {
        }
    }
}
