package common.protocol;

/**
 * The server's answer to one request.
 * Create it with ok(), error() or conflict(), so the two flags are never mixed up.
 */
public class Response extends Message {
    // Same number as the request, so the client knows which request was answered.
    private final long requestId;
    private final boolean success;
    // True when the request failed because another client changed the item first (Race Condition).
    private final boolean conflict;
    private final String errorMessage;
    // The result, for example the equipment list. It must be Serializable.
    private final Object payload;

    // Private: use ok(), error() or conflict() instead.
    private Response(MessageType type, long requestId, boolean success, boolean conflict,
                     String errorMessage, Object payload) {
        super(type);
        this.requestId = requestId;
        this.success = success;
        this.conflict = conflict;
        this.errorMessage = errorMessage;
        this.payload = payload;
    }

    // The request succeeded. payload is the result (null if there is nothing to return).
    public static Response ok(Request request, Object payload) {
        return new Response(request.getType(), request.getRequestId(), true, false, null, payload);
    }

    // The request failed for a normal reason, for example MySQL is down.
    public static Response error(Request request, String errorMessage) {
        return new Response(request.getType(), request.getRequestId(), false, false, errorMessage, null);
    }

    // Another client changed the item first (Race Condition).
    public static Response conflict(Request request, String errorMessage) {
        return new Response(request.getType(), request.getRequestId(), false, true, errorMessage, null);
    }

    public long getRequestId() {
        return requestId;
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isConflict() {
        return conflict;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Object getPayload() {
        return payload;
    }
}
