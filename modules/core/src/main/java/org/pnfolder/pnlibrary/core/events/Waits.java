package org.pnfolder.pnlibrary.core.events;

import org.pnfolder.pnlibrary.api.events.inspect.WaitingListener;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** The listeners events are waiting for now. */
final class Waits implements AutoCloseable {
    private final Set<Wait> active = ConcurrentHashMap.newKeySet();

    /**
     * Completes when {@code stage} does, or when the listener is removed. The plugin's own future is never completed or
     * cancelled by the bus.
     */
    CompletableFuture<Void> await(ListenerSubscription subscription, String eventName, CompletionStage<?> stage) {
        Wait wait = new Wait(subscription, eventName);
        active.add(wait);
        wait.done.whenComplete((value, error) -> active.remove(wait));
        stage.whenComplete((value, error) -> {
            if (error == null) {
                wait.done.complete(null);
            } else {
                wait.done.completeExceptionally(error);
            }
        });
        // The listener may have been removed between its call and this registration.
        if (subscription.isClosed()) {
            cancel(subscription);
        }
        return wait.done;
    }

    void cancel(ListenerSubscription subscription) {
        for (Wait wait : active) {
            if (wait.subscription == subscription) {
                wait.done.completeExceptionally(new CancellationException("The listener was removed while the event waited"));
            }
        }
    }

    List<WaitingListener> snapshot() {
        long now = System.nanoTime();
        List<WaitingListener> found = new ArrayList<>();
        for (Wait wait : active) {
            found.add(new WaitingListener(wait.subscription.info(), wait.eventName, Duration.ofNanos(now - wait.started)));
        }
        Collections.sort(found, (left, right) -> right.getWaited().compareTo(left.getWaited()));
        return found;
    }

    @Override
    public void close() {
        for (Wait wait : active) {
            wait.done.completeExceptionally(new CancellationException("The event bus is closing"));
        }
    }

    private static final class Wait {
        final ListenerSubscription subscription;
        final String eventName;
        final long started = System.nanoTime();
        final CompletableFuture<Void> done = new CompletableFuture<>();

        Wait(ListenerSubscription subscription, String eventName) {
            this.subscription = subscription;
            this.eventName = eventName;
        }
    }
}
