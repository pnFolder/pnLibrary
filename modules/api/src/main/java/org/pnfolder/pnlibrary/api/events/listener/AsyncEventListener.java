package org.pnfolder.pnlibrary.api.events.listener;

import java.util.concurrent.CompletionStage;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.events.Event;

/**
 * A listener the event waits for: listeners after it run only once the returned stage completes.
 *
 * @param <E> event type
 */
@FunctionalInterface
public interface AsyncEventListener<E extends Event> {
    /** Starts the work; change the event before completing the stage, later changes may be missed. */
    @NotNull
    CompletionStage<?> handle(@NotNull E event);
}
