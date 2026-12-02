package org.pnfolder.pnlibrary.api.events.inspect;

import java.time.Duration;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

/** One event that is waiting for a listener right now, returned by {@link EventInspector#waiting()}. */
public final class WaitingListener {
    private final ListenerInfo listener;
    private final String eventName;
    private final Duration waited;

    /** A snapshot of one wait. */
    public WaitingListener(
            @NotNull ListenerInfo listener, @NotNull String eventName, @NotNull Duration waited) {
        this.listener = Objects.requireNonNull(listener, "listener");
        this.eventName = Objects.requireNonNull(eventName, "eventName");
        this.waited = Objects.requireNonNull(waited, "waited");
    }

    /** The listener the event waits for. */
    @NotNull
    public ListenerInfo getListener() {
        return listener;
    }

    /** {@code Event.getEventName()} of the waiting event. */
    @NotNull
    public String getEventName() {
        return eventName;
    }

    /** How long it has waited so far. */
    @NotNull
    public Duration getWaited() {
        return waited;
    }

    @Override
    public String toString() {
        return "WaitingListener(" + listener.getPlugin() + ", " + eventName + ", waited=" + waited + ")";
    }
}
