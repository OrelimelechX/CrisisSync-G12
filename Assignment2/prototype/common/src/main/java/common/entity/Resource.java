package common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Base class for every resource that can be reserved.
 * It is Serializable so OCSF can send it over the network (subclasses get this too).
 */
public abstract class Resource implements Serializable {
    private final int resourceId;
    private final LocalDateTime lastStatusUpdate;
    // Row version from the database. The server rejects an update if the version changed (Race Condition guard).
    private final int version;

    // Protected: only subclasses call this constructor.
    protected Resource(int resourceId, LocalDateTime lastStatusUpdate, int version) {
        this.resourceId = resourceId;
        this.lastStatusUpdate = lastStatusUpdate;
        this.version = version;
    }

    public int getResourceId() {
        return resourceId;
    }

    public LocalDateTime getLastStatusUpdate() {
        return lastStatusUpdate;
    }

    public int getVersion() {
        return version;
    }

    // Each subclass decides when it is available.
    public abstract boolean isAvailable();
}
