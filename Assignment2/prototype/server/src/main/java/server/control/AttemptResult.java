package server.control;

/**
 * How one client's try to change an item ended, in a race for the same item.
 * A change the rules forbid (REJECTED in the log) is not here: nobody raced, so it is not a result of a race.
 */
public enum AttemptResult {
    // This client saved the change.
    WON,
    // Another client changed the item first: the version this client saw is no longer the saved one.
    BLOCKED_VERSION,
    // This client waited for the row lock longer than MySQL allows (5 seconds) and gave up.
    BLOCKED_TIMEOUT;

    public boolean isBlocked() {
        return this != WON;
    }
}
