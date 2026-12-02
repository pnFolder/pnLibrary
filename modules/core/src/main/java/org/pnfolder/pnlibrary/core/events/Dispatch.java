package org.pnfolder.pnlibrary.core.events;

import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.inspect.trace.EventTrace;
import org.pnfolder.pnlibrary.common.lang.Failures;
import org.pnfolder.pnlibrary.core.events.inspect.trace.EventTracer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;

/** One call of one event: walks its listeners, pausing on those that have to be waited for. */
final class Dispatch {
    private final Event event;
    private final DispatchMode mode;
    private final List<ListenerSubscription> listeners;
    private final EventTracer tracer;
    private final EventErrorLogger errorLogger;
    private final Waits waits;
    private final Class<? extends Event> tracedAs;
    private final List<EventTrace.Step> steps;
    private int index;

    Dispatch(Event event, DispatchMode mode, List<ListenerSubscription> listeners, EventTracer tracer,
            EventErrorLogger errorLogger, Waits waits) {
        this.event = event;
        this.mode = mode;
        this.listeners = listeners;
        this.tracer = tracer;
        this.errorLogger = errorLogger;
        this.waits = waits;
        this.tracedAs = tracer.tracedAs(event.getClass());
        this.steps = tracedAs != null ? new ArrayList<>(listeners.size()) : null;
    }

    /** Runs every listener on this thread; a listener that would need waiting counts as failed. */
    void run() {
        event.bindDispatch(mode, Thread.currentThread());
        while (index < listeners.size()) {
            ListenerSubscription subscription = listeners.get(index++);
            Call call = start(subscription);
            if (call == null) {
                continue;
            }
            if (subscription.isWaiting()) {
                call.fail(new IllegalStateException("The event was called synchronously and cannot wait for this listener"));
                continue;
            }
            try {
                subscription.invoke(event);
                call.succeed();
            } catch (Throwable error) {
                call.fail(error);
            }
        }
        finish();
    }

    /** Runs the listeners on this thread and, after every wait, on {@code executor}; completes {@code done} at the end. */
    void runWaiting(Executor executor, CompletableFuture<Void> done) {
        try {
            event.bindDispatch(mode, Thread.currentThread());
            while (index < listeners.size()) {
                ListenerSubscription subscription = listeners.get(index++);
                Call call = start(subscription);
                if (call == null) {
                    continue;
                }
                CompletionStage<?> stage;
                try {
                    stage = subscription.invoke(event);
                } catch (Throwable error) {
                    call.fail(error);
                    continue;
                }
                if (stage == null) {
                    call.succeed();
                    continue;
                }
                waits.await(subscription, event.getEventName(), stage).whenComplete((value, error) -> {
                    try {
                        if (error == null) {
                            call.succeed();
                        } else {
                            call.fail(error instanceof CompletionException && error.getCause() != null
                                    ? error.getCause() : error);
                        }
                        executor.execute(() -> runWaiting(executor, done));
                    } catch (Throwable broken) {
                        done.completeExceptionally(broken);
                    }
                });
                return;
            }
            finish();
            done.complete(null);
        } catch (Throwable error) {
            done.completeExceptionally(error);
        }
    }

    private void finish() {
        if (tracedAs != null) {
            tracer.record(tracedAs, event, steps, mode);
        }
    }

    @Nullable
    private Call start(ListenerSubscription subscription) {
        if (subscription.isClosed()) {
            return null;
        }
        String before = steps != null ? tracer.resultText(event) : null;
        if (subscription.isIgnoreDenied() && !event.isAllowed()) {
            record(subscription, true, false, 0, before, before);
            return null;
        }
        subscription.beginInvocation();
        return new Call(subscription, before);
    }

    private void record(ListenerSubscription subscription, boolean skipped, boolean failed, long nanos,
            @Nullable String before, @Nullable String after) {
        if (steps != null) {
            PluginEventScope scope = subscription.getScope();
            steps.add(new EventTrace.Step(scope.getPlugin(), scope.getModule(), subscription.getPriority(), skipped, failed,
                    nanos, before, after));
        }
    }

    private final class Call {
        private final ListenerSubscription subscription;
        private final String before;
        private final long started = System.nanoTime();

        Call(ListenerSubscription subscription, @Nullable String before) {
            this.subscription = subscription;
            this.before = before;
        }

        void succeed() {
            end(false);
        }

        // A broken listener is logged and skipped; a dying JVM (out of memory, stack overflow) is not ours to hide.
        void fail(Throwable error) {
            subscription.recordFailure();
            end(true);
            Failures.rethrowIfFatal(error);
            Failures.runCatchingNonFatal(() -> {
                errorLogger.log(subscription.getScope().getPlugin(),
                        "[pnLibrary/events] Listener failed for " + event.getClass().getName(), error);
                return null;
            });
        }

        private void end(boolean failed) {
            long elapsed = System.nanoTime() - started;
            subscription.recordElapsed(elapsed);
            record(subscription, false, failed, elapsed, before, steps != null ? tracer.resultText(event) : null);
        }
    }
}
