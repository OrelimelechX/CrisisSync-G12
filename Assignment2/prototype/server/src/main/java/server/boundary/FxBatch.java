package server.boundary;

import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Passes items from the clients' threads to the JavaFX thread in groups.
 * Each item waits in a thread-safe queue. Only one Platform.runLater is waiting at a time,
 * and it takes everything in the queue at once. So a burst of 50 log lines is one screen update, not 50,
 * and the window does not freeze when 100 clients race at the same time.
 */
final class FxBatch<T> {
    private final Queue<T> queue = new ConcurrentLinkedQueue<>();
    // True while a runLater is already on its way. compareAndSet makes sure only one is sent.
    private final AtomicBoolean scheduled = new AtomicBoolean(false);
    // What to do with a group of items, on the JavaFX thread.
    private final Consumer<List<T>> handler;

    FxBatch(Consumer<List<T>> handler) {
        this.handler = handler;
    }

    // Any thread can call this.
    void post(T item) {
        queue.add(item);
        if (scheduled.compareAndSet(false, true)) {
            Platform.runLater(this::drain);
        }
    }

    // On the JavaFX thread: hand over everything that is waiting.
    private void drain() {
        // Reset first: an item that arrives while we drain sends a new runLater, so it is never lost.
        scheduled.set(false);
        List<T> items = new ArrayList<>();
        for (T item = queue.poll(); item != null; item = queue.poll()) {
            items.add(item);
        }
        if (!items.isEmpty()) {
            handler.accept(items);
        }
    }
}
