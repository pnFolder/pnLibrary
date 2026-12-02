package org.pnfolder.pnlibrary.core.events;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.events.ResultedEvent;
import org.pnfolder.pnlibrary.api.events.bus.EventScope;
import org.pnfolder.pnlibrary.api.events.listener.EventHandler;
import org.pnfolder.pnlibrary.api.events.listener.EventSubscription;
import org.pnfolder.pnlibrary.api.events.listener.Listener;
import org.pnfolder.pnlibrary.api.events.player.PlayerLoginCheckEvent;
import org.pnfolder.pnlibrary.api.plugin.PluginId;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventWaitingTest {
    private final EventDispatcher bus = new EventDispatcher((plugin, message, error) -> { });
    private final EventScope scope = bus.scope(PluginId.of("shop"));

    @AfterEach
    void close() {
        bus.close();
    }

    private static PlayerLoginCheckEvent login() {
        return new PlayerLoginCheckEvent(UUID.randomUUID(), "Steve");
    }

    private CompletableFuture<PlayerLoginCheckEvent> call() {
        return bus.callEventAsync(login()).toCompletableFuture();
    }

    private static PlayerLoginCheckEvent done(CompletableFuture<PlayerLoginCheckEvent> call) throws Exception {
        return call.get(5, TimeUnit.SECONDS);
    }

    private void awaitWaiting() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (bus.getInspector().waiting().isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertEquals(1, bus.getInspector().waiting().size());
    }

    @Test
    void nextListenerRunsOnlyAfterTheStageCompletes() throws Exception {
        CompletableFuture<Void> loading = new CompletableFuture<>();
        List<String> order = new ArrayList<>();
        scope.on(PlayerLoginCheckEvent.class).priority(1).listenAsync(event -> loading);
        scope.subscribe(PlayerLoginCheckEvent.class, 2, event -> order.add("second"));

        CompletableFuture<PlayerLoginCheckEvent> call = call();
        awaitWaiting();
        assertTrue(order.isEmpty());
        assertFalse(call.isDone());

        loading.complete(null);
        done(call);
        assertEquals(1, order.size());
        assertTrue(bus.getInspector().waiting().isEmpty());
    }

    @Test
    void failedStageIsCountedAndTheEventGoesOn() throws Exception {
        CompletableFuture<Void> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("database is down"));
        scope.subscribeAsync(PlayerLoginCheckEvent.class, event -> failed);

        assertTrue(done(call()).isAllowed());
        assertEquals(1, bus.getInspector().listeners(PlayerLoginCheckEvent.class).get(0).getFailures());
    }

    @Test
    void removingTheListenerReleasesTheEvent() throws Exception {
        EventSubscription subscription = scope.on(PlayerLoginCheckEvent.class)
                .listenAsync(event -> new CompletableFuture<>());
        CompletableFuture<PlayerLoginCheckEvent> call = call();
        awaitWaiting();

        subscription.close();

        assertTrue(done(call).isAllowed());
    }

    @Test
    void annotatedMethodReturningAStageIsAwaited() throws Exception {
        scope.register(new Refusing());

        assertFalse(done(call()).isAllowed());
    }

    @Test
    void synchronousCallDoesNotRunAWaitingListener() {
        List<String> ran = new ArrayList<>();
        scope.subscribeAsync(SyncCheck.class, event -> {
            ran.add("ran");
            return CompletableFuture.completedFuture(null);
        });

        assertTrue(bus.callEvent(new SyncCheck()).isAllowed());
        assertTrue(ran.isEmpty());
        assertEquals(1, bus.getInspector().listeners(SyncCheck.class).get(0).getFailures());
        assertThrows(IllegalStateException.class, () -> bus.callEvent(login()));
    }

    static final class Refusing implements Listener {
        @EventHandler
        CompletionStage<Void> check(PlayerLoginCheckEvent event) {
            return CompletableFuture.runAsync(() ->
                    event.setResult(ResultedEvent.ComponentResult.denied(Component.text("нет"))));
        }
    }
}
