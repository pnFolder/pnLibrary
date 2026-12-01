package org.pnfolder.pnlibrary.api.events.bus;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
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

    /**
     * Dispatches {@code event} on the bus's own background thread ({@link DispatchMode#ASYNC}) and completes with the
     * same instance once every listener has run. Listeners must not touch the game world; use the overload with an
     * executor when they need to.
     */
    @NotNull
    <E extends Event> CompletionStage<E> callEventAsync(@NotNull E event);

    /**
     * Dispatches {@code event} on {@code executor} and completes with the same instance once every listener has run.
     * Listeners then run on the executor's thread, not the caller's, so pass a platform-appropriate executor (for
     * example one that hops to the server thread) when listeners touch the game world.
     */
    @NotNull
    <E extends Event> CompletionStage<E> callEventAsync(@NotNull E event, @NotNull Executor executor);
}
