package common.protocol;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A request from a client to the server.
 */
public class Request extends Message {
    // Parameter names, so the client and the server use the same spelling.
    public static final String PARAM_EQUIPMENT_ID = "equipmentId";
    public static final String PARAM_STATUS = "status";
    public static final String PARAM_STATION_ID = "stationId";
    public static final String PARAM_VERSION = "version";

    // Shared counter: every new request gets the next number. AtomicLong is safe when several threads use it.
    private static final AtomicLong NEXT_ID = new AtomicLong(1);
    private final long requestId;
    // HashMap, because it is Serializable.
    private final HashMap<String, Object> parameters;

    public Request(MessageType type, Map<String, Object> parameters) {
        super(type);
        this.requestId = NEXT_ID.getAndIncrement();
        // Copy into a HashMap, so what we keep can always be sent over the network.
        this.parameters = new HashMap<>(parameters);
    }

    // For requests without parameters, like GetEquipment.
    public Request(MessageType type) {
        this(type, Map.of());
    }

    public Object getParameter(String key) {
        return parameters.get(key);
    }

    public long getRequestId() {
        return requestId;
    }
}
