package org.pnfolder.pnlibrary.core.events;

import java.util.Objects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.EventScope;
import org.pnfolder.pnlibrary.api.events.bus.EventService;
import org.pnfolder.pnlibrary.api.events.inspect.EventInspector;
import org.pnfolder.pnlibrary.api.plugin.ModuleId;
import org.pnfolder.pnlibrary.api.plugin.PluginId;
import org.pnfolder.pnlibrary.common.concurrent.ManagedWorker;
import org.pnfolder.pnlibrary.core.events.inspect.EventCounters;
import org.pnfolder.pnlibrary.core.events.inspect.history.EventHistory;
import org.pnfolder.pnlibrary.core.events.inspect.trace.EventTracer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/** Calls events on the listeners of every plugin, in priority order, and keeps the counters of what happened. */
public final class EventDispatcher implements EventService {
    private static final int ASYNC_THREADS = 2;

    private final EventHistory history;
    private final EventErrorLogger errorLogger;
    private final Map<PluginId, PluginEventScope> scopes = new HashMap<>();
    private final CopyOnWriteArrayList<ListenerSubscription> subscriptions = new CopyOnWriteArrayList<>();
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final ManagedWorker worker = new ManagedWorker("pnLibrary-events", ASYNC_THREADS);
    private final HandlerCache<ListenerSubscription> handlers;
    private final EventTracer tracer = new EventTracer();
    private final EventCounters counters;
    private final EventInspector inspector;
    private final Waits waits = new Waits();

    /** A dispatcher that keeps no history. */
    public EventDispatcher(@NotNull EventErrorLogger errorLogger) {
        this(null, errorLogger);
    }

    /** A dispatcher that counts calls in {@code history} and passes listener failures to {@code errorLogger}. */
    public EventDispatcher(@Nullable EventHistory history, @NotNull EventErrorLogger errorLogger) {
        this.history = history;
        this.errorLogger = Objects.requireNonNull(errorLogger, "errorLogger");
        this.counters = new EventCounters(history);
        this.handlers = new HandlerCache<>(
                () -> subscriptions,
                (subscription, type) -> !subscription.isClosed() && subscription.getEventType().isAssignableFrom(type),
                Comparator.comparingInt(ListenerSubscription::getPriority).thenComparingLong(ListenerSubscription::getOrder));
        this.inspector = new EventInspection(subscriptions, handlers, counters, history, worker, tracer, waits);
    }

    @NotNull
    @Override
    public EventScope scope(@NotNull PluginId pluginId) {
        return scopeFor(pluginId, pluginId, null);
    }

    @NotNull
    @Override
    public EventScope scope(@NotNull PluginId pluginId, @NotNull PluginId plugin, @NotNull ModuleId module) {
        return scopeFor(pluginId, plugin, module);
    }

    private EventScope scopeFor(PluginId pluginId, PluginId plugin, @Nullable ModuleId module) {
        synchronized (scopes) {
            checkOpen();
            PluginEventScope scope = scopes.get(pluginId);
            if (scope == null) {
                scope = new PluginEventScope(this, pluginId, plugin, module);
                scopes.put(pluginId, scope);
            }
            return scope;
        }
    }

    @NotNull
    @Override
    public <E extends Event> E callEvent(@NotNull E event) {
        DispatchRule.check(event, DispatchMode.SYNC);
        return callAs(event, DispatchMode.SYNC);
    }

    @NotNull
    @Override
    public <E extends Event> CompletionStage<E> callEventAsync(@NotNull E event) {
        DispatchRule.check(event, DispatchMode.ASYNC);
        CompletableFuture<E> done = new CompletableFuture<>();
        worker.submit(() -> {
            start(event, this::resume, done);
            return null;
        }).whenComplete((value, error) -> {
            if (error != null) {
                done.completeExceptionally(error);
            }
        });
        return done;
    }

    @NotNull
    @Override
    public <E extends Event> CompletionStage<E> callEventAsync(@NotNull E event, @NotNull Executor executor) {
        DispatchRule.check(event, DispatchMode.ASYNC);
        CompletableFuture<E> done = new CompletableFuture<>();
        executor.execute(() -> start(event, executor, done));
        return done;
    }

    // An event already under way must finish even when the queue of new work is full.
    private void resume(Runnable task) {
        CompletableFuture<Object> accepted = worker.submit(() -> {
            task.run();
            return null;
        });
        if (accepted.isCompletedExceptionally()) {
            task.run();
        }
    }

    private <E extends Event> void start(E event, Executor executor, CompletableFuture<E> done) {
        try {
            checkOpen();
            CompletableFuture<Void> listeners = new CompletableFuture<>();
            listeners.whenComplete((value, error) -> {
                counters.count(event);
                if (error == null) {
                    done.complete(event);
                } else {
                    done.completeExceptionally(error);
                }
            });
            dispatch(event, DispatchMode.ASYNC).runWaiting(executor, listeners);
        } catch (Throwable error) {
            done.completeExceptionally(error);
        }
    }

    private <E extends Event> E callAs(E event, DispatchMode mode) {
        checkOpen();
        try {
            dispatch(event, mode).run();
        } finally {
            counters.count(event);
        }
        return event;
    }

    private Dispatch dispatch(Event event, DispatchMode mode) {
        return new Dispatch(event, mode, handlers.handlersFor(event.getClass()), tracer, errorLogger, waits);
    }

    @NotNull
    @Override
    public EventInspector getInspector() {
        return inspector;
    }

    @Override
    public void unregisterAll(@NotNull PluginId pluginId) {
        PluginEventScope removed;
        synchronized (scopes) {
            removed = scopes.remove(pluginId);
        }
        if (removed != null) {
            removed.closeInternal();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        List<PluginEventScope> current;
        synchronized (scopes) {
            current = new ArrayList<>(scopes.values());
            scopes.clear();
        }
        for (PluginEventScope scope : current) {
            scope.closeInternal();
        }
        subscriptions.clear();
        handlers.invalidate(null);
        waits.close();
        worker.close();
        if (history != null) {
            history.close();
        }
    }

    boolean isClosed() {
        return closed.get();
    }

    long nextOrder() {
        return sequence.getAndIncrement();
    }

    void addSubscription(ListenerSubscription subscription) {
        subscriptions.add(subscription);
        handlers.invalidate(subscription.getEventType());
    }

    void removeSubscription(ListenerSubscription subscription) {
        subscriptions.remove(subscription);
        handlers.invalidate(subscription.getEventType());
        waits.cancel(subscription);
    }

    void removeScope(PluginId pluginId, PluginEventScope scope) {
        synchronized (scopes) {
            if (scopes.get(pluginId) == scope) {
                scopes.remove(pluginId);
            }
        }
    }

    private void checkOpen() {
        if (closed.get()) {
            throw new IllegalStateException("EventService is closed");
        }
    }
}
