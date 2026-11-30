package common.protocol;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Base class for every message sent through OCSF.
 * It is Serializable, so all subclasses can be sent over the network.
 */
public abstract class Message implements Serializable {
    private final MessageType type;
    private final LocalDateTime createdAt;

    protected Message(MessageType type) {
        this.type = type;
        // Set here, so the creation time is always correct.
        this.createdAt = LocalDateTime.now();
    }

    public MessageType getType() {
        return type;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
