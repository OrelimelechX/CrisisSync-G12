package client.control;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.protocol.MessageType;
import common.protocol.Request;
import common.protocol.Response;
import common.protocol.UpdateMessage;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Asks the server for the equipment list, sends status updates,
 * and tells the screen what happened.
 * The screen gives this controller short pieces of code to run (callbacks),
 * so the controller never needs to know the screen.
 */
public class ResourceClientController extends ClientController {
    // What the screen does when the equipment list arrives.
    private Consumer<List<Equipment>> onEquipmentList;
    // What the screen does when an update worked.
    private Runnable onUpdateSuccess;
    // What the screen does when another client changed the item first (Race Condition).
    private Consumer<String> onConflict;
    // What the screen does on any other error, including a change the server's rules reject.
    private Consumer<String> onError;
    // What the screen does when another client changed data: gets the numbers of the changed items.
    private Consumer<List<Integer>> onLiveUpdate;

    // The status filter of the last list request (null = all items). Every refresh asks for the same
    // filter again, so the server keeps doing the filtering (READ with WHERE).
    private EquipmentStatus lastFilter;

    public ResourceClientController(CrisisSyncClient client) {
        super(client);
    }

    public void setOnEquipmentList(Consumer<List<Equipment>> onEquipmentList) {
        this.onEquipmentList = onEquipmentList;
    }

    public void setOnUpdateSuccess(Runnable onUpdateSuccess) {
        this.onUpdateSuccess = onUpdateSuccess;
    }

    public void setOnConflict(Consumer<String> onConflict) {
        this.onConflict = onConflict;
    }

    public void setOnError(Consumer<String> onError) {
        this.onError = onError;
    }

    public void setOnLiveUpdate(Consumer<List<Integer>> onLiveUpdate) {
        this.onLiveUpdate = onLiveUpdate;
    }

    // Tells the screen about an error. Without a screen (for example in a test), prints it.
    private void reportError(String message) {
        if (onError != null) {
            onError.accept(message);
        } else {
            System.out.println("Error: " + message);
        }
    }

    // Asks the server for all equipment. The list arrives later in handleResponse().
    public void requestEquipmentList() {
        requestEquipmentList(null);
    }

    // READ with a filter: only items with this status. null means all items.
    // The filter is remembered for the refreshes that follow.
    public void requestEquipmentList(EquipmentStatus status) {
        lastFilter = status;
        Map<String, Object> parameters = status == null ? Map.of() : Map.of(Request.PARAM_STATUS, status);
        try {
            send(MessageType.GetEquipment, parameters);
        } catch (IOException e) {
            reportError("Failed to request equipment list: " + e.getMessage());
        }
    }

    // Asks again for the list the screen shows now, with the same filter.
    private void refresh() {
        requestEquipmentList(lastFilter);
    }

    // Asks the server to change the status and station of one item.
    // version is the one the user saw when choosing the row, so the server can detect a Race Condition.
    public void updateEquipmentStatus(int equipmentId, EquipmentStatus status, int stationId, int version) {
        try {
            send(MessageType.UpdateEquipmentStatus, Map.of(
                    Request.PARAM_EQUIPMENT_ID, equipmentId,
                    Request.PARAM_STATUS, status,
                    Request.PARAM_STATION_ID, stationId,
                    Request.PARAM_VERSION, version));
        } catch (IOException e) {
            reportError("Failed to update equipment status: " + e.getMessage());
        }
    }

    // Every answer from the server arrives here. This controller handles only its own two types.
    @Override
    @SuppressWarnings("unchecked") // The server always puts a List<Equipment> in a GetEquipment answer.
    public void handleResponse(Response response) {
        if (response.getType() == MessageType.GetEquipment) {
            if (response.isSuccess()) {
                List<Equipment> equipmentList = (List<Equipment>) response.getPayload();
                if (onEquipmentList != null) {
                    onEquipmentList.accept(equipmentList);
                }
            } else {
                reportError("Failed to get equipment list: " + response.getErrorMessage());
            }
        } else if (response.getType() == MessageType.UpdateEquipmentStatus) {
            if (response.isSuccess()) {
                if (onUpdateSuccess != null) {
                    onUpdateSuccess.run();
                }
            } else if (response.isConflict()) {
                if (onConflict != null) {
                    onConflict.accept(response.getErrorMessage());
                } else {
                    System.out.println("Conflict: " + response.getErrorMessage());
                }
                // Show the loser what is really saved in MySQL now.
                refresh();
            } else {
                // The server's text is already written for the user (for example
                // "Item 103 is out of service and cannot be reserved."), so it is passed on as is.
                reportError(response.getErrorMessage());
            }
        }
    }

    @Override
    public void handleUpdate(UpdateMessage update) {
        // Live sync: first tell the screen which items changed, then ask for the fresh list.
        if (onLiveUpdate != null) {
            onLiveUpdate.accept(update.getChangedResourceIds());
        }
        refresh();
    }
}
