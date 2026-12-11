package server.control;

/**
 * One finished try to change an item, sent to the monitor screen (ServerEvents.lockAttemptFinished).
 * The screen groups tries by (equipmentId, sawVersion) into one conflict card: everybody who saw the same
 * version of the same item raced for it, and at most one of them could win.
 * A record: Java creates the constructor and the getters (clientId(), equipmentId(), ...) by itself.
 *
 * @param clientId         the client's running number, as in the clients list
 * @param equipmentId      the item the client tried to change
 * @param sawVersion       the item's version when the client read it (the version it sent)
 * @param result           won, or why it was blocked
 * @param waitedMillis     how long the try waited for the row lock
 * @param finishedAtMillis wall-clock time when the try ended (System.currentTimeMillis())
 * @param detail           short text for the screen only, for example "v4 -> v5" or "now v5"
 */
public record LockAttempt(int clientId, int equipmentId, int sawVersion, AttemptResult result,
                          long waitedMillis, long finishedAtMillis, String detail) {
}
