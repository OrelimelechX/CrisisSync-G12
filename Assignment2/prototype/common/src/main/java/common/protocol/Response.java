package common.protocol;

/**
 * The server's answer to one request.
 */
public class Response extends Message
{
    // Same number as the request, so the client knows which request was answered.
    private long requestId;
    private boolean success;
    private String errorMessage;
    // The result, for example the equipment list. It must be Serializable.
    private Object payload;

    public Response(MessageType type, long requestId, boolean success, String errorMessage, Object payload) {
        super(type);
        this.requestId = requestId;
        this.success = success;
        this.errorMessage = errorMessage;
        this.payload = payload;
    }

    public long getRequestId() {
        return requestId;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Object getPayload() {
        return payload;
    }
}
