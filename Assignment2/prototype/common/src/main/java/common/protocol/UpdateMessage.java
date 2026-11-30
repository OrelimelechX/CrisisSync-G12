package common.protocol;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sent by the server to all clients after a change is saved,
 * so every screen refreshes without pressing Refresh.
 */
public class UpdateMessage extends Message {
    private final ArrayList<Integer> changedResourceIds;
    private final LocalDateTime committedAt;

    public UpdateMessage(List<Integer> changedResourceIds, LocalDateTime committedAt) {
        // The type is always Update.
        super(MessageType.Update);
        // Copy into an ArrayList, because it is Serializable.
        this.changedResourceIds = new ArrayList<>(changedResourceIds);
        this.committedAt = committedAt;
    }

    public ArrayList<Integer> getChangedResourceIds() {
        return changedResourceIds;
    }

    public LocalDateTime getCommittedAt() {
        return committedAt;
    }
}
