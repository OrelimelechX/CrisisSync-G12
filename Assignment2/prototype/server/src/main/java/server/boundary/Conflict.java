package server.boundary;

import server.control.LockAttempt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One conflict card: every try to change the same item from the same version.
 * They all saw the same version, so at most one of them could win; the others were blocked.
 * The grouping follows what really happened (the version each client saw), not how close in time the tries were.
 */
final class Conflict {
    // The key of a conflict: the item, and the version the clients saw.
    record Key(int equipmentId, int sawVersion) {
        static Key of(LockAttempt attempt) {
            return new Key(attempt.equipmentId(), attempt.sawVersion());
        }
    }

    private final Key key;
    private LockAttempt winner;
    private final List<LockAttempt> blocked = new ArrayList<>();
    private long lastAtMillis;

    Conflict(Key key) {
        this.key = key;
    }

    void add(LockAttempt attempt) {
        if (attempt.result().isBlocked()) {
            blocked.add(attempt);
        } else {
            winner = attempt;
        }
        lastAtMillis = Math.max(lastAtMillis, attempt.finishedAtMillis());
    }

    // Only a try that somebody lost is a conflict. A client that won alone is not shown.
    boolean hasBlocked() {
        return !blocked.isEmpty();
    }

    int equipmentId() {
        return key.equipmentId();
    }

    // The client that won, or null (for example when all of them waited too long for the lock).
    LockAttempt winner() {
        return winner;
    }

    List<LockAttempt> blocked() {
        return Collections.unmodifiableList(blocked);
    }

    long lastAtMillis() {
        return lastAtMillis;
    }
}
