package org.pnfolder.pnlibrary.api.events.bus;

import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.events.Event;

/** Anything that can call an event: the whole bus or one plugin scope. */
public interface EventPublisher {
    /**
     * Invokes every matching listener synchronously and returns the same event instance. Listener-written fields and
     * results are final when this method returns.
     */
    @NotNull
    <E extends Event> E callEvent(@NotNull E event);
}
