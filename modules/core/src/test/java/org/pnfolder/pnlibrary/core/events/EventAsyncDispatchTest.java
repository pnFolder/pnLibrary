package org.pnfolder.pnlibrary.core.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.pnfolder.pnlibrary.core.events.EventFixtures.ignoringErrors;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.events.ResultedEvent;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;
import org.pnfolder.pnlibrary.api.events.bus.EventScope;
import org.pnfolder.pnlibrary.api.events.listener.EventPriority;
import org.pnfolder.pnlibrary.api.plugin.PluginId;
import org.pnfolder.pnlibrary.core.events.EventFixtures.ResultEvent;
import org.pnfolder.pnlibrary.core.events.EventFixtures.TestEvent;

class EventAsyncDispatchTest {
    @Test
    void callResultReturnsTheTypedResultTheListenersLeft() {
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        org.pnfolder.pnlibrary.api.runtime.PnLibrary library = org.mockito.Mockito.mock(org.pnfolder.pnlibrary.api.runtime.PnLibrary.class);
        org.mockito.Mockito.when(library.getEvents()).thenReturn(events);
        org.pnfolder.pnlibrary.api.runtime.PnLibraryProvider.install(library);
        try {
            events.scope(PluginId.of("test")).subscribe(ResultEvent.class, EventPriority.NORMAL, event ->
                    event.setResult(ResultedEvent.ComponentResult.denied(Component.text("closed"))));

            ResultedEvent.ComponentResult result = new ResultEvent().callResult();

            assertFalse(result.isAllowed());
            assertEquals(Component.text("closed"), result.getReason());
        } finally {
            org.pnfolder.pnlibrary.api.runtime.PnLibraryProvider.clear(library);
            events.close();
        }
    }

    @Test
    void asyncCallRunsListenersOnTheGivenExecutorAndCompletesWithTheSameEvent() throws Exception {
        AtomicReference<Thread> listenerThread = new AtomicReference<>();
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "event-test-worker"));
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        try {
            events.scope(PluginId.of("test")).subscribe(TestEvent.class, event -> listenerThread.set(Thread.currentThread()));
            TestEvent event = new TestEvent();
            TestEvent done = events.callEventAsync(event, executor).toCompletableFuture().get(5, TimeUnit.SECONDS);
            assertSame(event, done);
            assertEquals("event-test-worker", listenerThread.get().getName());
        } finally {
            events.close();
            executor.shutdownNow();
        }
    }

    @Test
    void eventKnowsItsDispatchModeAndThread() throws Exception {
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        try {
            List<Boolean> seen = new CopyOnWriteArrayList<>();
            events.scope(PluginId.of("test")).subscribe(TestEvent.class, event -> seen.add(event.isAsync()));
            TestEvent event = new TestEvent();
            assertNull(event.getDispatchMode());
            events.callEvent(event);
            assertEquals(DispatchMode.SYNC, event.getDispatchMode());
            events.callEventAsync(event).toCompletableFuture().get(5, TimeUnit.SECONDS);
            assertEquals("pnLibrary-events", event.getDispatchThread().getName());
            assertEquals(Arrays.asList(false, true), new ArrayList<>(seen));
        } finally {
            events.close();
        }
    }

    @Test
    void scopeCallsEventSyncAsyncAndOnAnExecutorWithTheSameResultAsTheBus() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "scope-test-worker"));
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        try {
            EventScope scope = events.scope(PluginId.of("test"));
            List<String> threads = new CopyOnWriteArrayList<>();
            scope.subscribe(TestEvent.class, event -> threads.add(event.isAsync() + ":" + Thread.currentThread().getName()));

            TestEvent sync = new TestEvent();
            assertSame(sync, scope.callEvent(sync));
            assertEquals(DispatchMode.SYNC, sync.getDispatchMode());

            TestEvent background = new TestEvent();
            assertSame(background, scope.callEventAsync(background).toCompletableFuture().get(5, TimeUnit.SECONDS));
            assertEquals(DispatchMode.ASYNC, background.getDispatchMode());

            TestEvent custom = new TestEvent();
            assertSame(custom, scope.callEventAsync(custom, executor).toCompletableFuture().get(5, TimeUnit.SECONDS));

            assertEquals(Thread.currentThread().getName(), threads.get(0).substring("false:".length()));
            assertEquals("true:pnLibrary-events", threads.get(1));
            assertEquals("true:scope-test-worker", threads.get(2));
        } finally {
            events.close();
            executor.shutdownNow();
        }
    }

    @Test
    void asyncResultIsFinalWhenTheStageCompletes() throws Exception {
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        try {
            EventScope scope = events.scope(PluginId.of("test"));
            scope.subscribe(ResultEvent.class, event -> event.setResult(ResultedEvent.ComponentResult.denied(Component.text("no"))));
            ResultEvent event = new ResultEvent();
            scope.callEventAsync(event).toCompletableFuture().get(5, TimeUnit.SECONDS);
            assertFalse(event.isAllowed());
            assertEquals(Component.text("no"), event.getDenyReason());
        } finally {
            events.close();
        }
    }

    @Test
    void closedScopeStillRefusesAsyncCallsAfterTheBusClosed() {
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        EventScope scope = events.scope(PluginId.of("test"));
        events.close();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> scope.callEvent(new TestEvent()));
    }

    @DispatchOnly(DispatchMode.SYNC)
    static class SyncOnlyEvent extends org.pnfolder.pnlibrary.api.events.Event {}

    static class SyncOnlyChild extends SyncOnlyEvent {}

    @DispatchOnly(DispatchMode.ASYNC)
    static class AsyncOnlyEvent extends org.pnfolder.pnlibrary.api.events.Event {}

    @Test
    void dispatchOnlyRejectsTheOtherModeBeforeAnyListenerRuns() throws Exception {
        EventDispatcher events = new EventDispatcher(ignoringErrors());
        try {
            List<String> ran = new CopyOnWriteArrayList<>();
            EventScope scope = events.scope(PluginId.of("test"));
            scope.subscribe(SyncOnlyEvent.class, event -> ran.add("sync"));
            scope.subscribe(AsyncOnlyEvent.class, event -> ran.add("async"));

            scope.callEvent(new SyncOnlyEvent());
            scope.callEvent(new SyncOnlyChild());
            scope.callEventAsync(new AsyncOnlyEvent()).toCompletableFuture().get(5, TimeUnit.SECONDS);
            assertEquals(Arrays.asList("sync", "sync", "async"), new ArrayList<>(ran));

            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                    () -> scope.callEventAsync(new SyncOnlyEvent()));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                    () -> scope.callEventAsync(new SyncOnlyChild(), Runnable::run));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                    () -> scope.callEvent(new AsyncOnlyEvent()));
            assertEquals(3, ran.size());
        } finally {
            events.close();
        }
    }
}
