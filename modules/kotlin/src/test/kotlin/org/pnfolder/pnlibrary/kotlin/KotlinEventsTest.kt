package org.pnfolder.pnlibrary.kotlin

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.pnfolder.pnlibrary.api.events.bus.EventScope
import org.pnfolder.pnlibrary.api.events.listener.AsyncEventListener
import org.pnfolder.pnlibrary.api.events.player.PlayerLoginCheckEvent
import java.util.UUID
import java.util.concurrent.TimeUnit

class KotlinEventsTest {
    @Test
    @Suppress("UNCHECKED_CAST")
    fun suspendingListenerCompletesItsStage() {
        val scope = mock(EventScope::class.java, org.mockito.Mockito.RETURNS_MOCKS)
        var seen = false
        scope.subscribeSuspend<PlayerLoginCheckEvent> { seen = true }

        val listener = ArgumentCaptor.forClass(AsyncEventListener::class.java)
        verify(scope).subscribeAsync(
            eq(PlayerLoginCheckEvent::class.java) ?: PlayerLoginCheckEvent::class.java,
            eq(0), eq(false),
            (listener.capture() ?: AsyncEventListener<PlayerLoginCheckEvent> { error("unused") })
                as AsyncEventListener<PlayerLoginCheckEvent>,
        )
        (listener.value as AsyncEventListener<PlayerLoginCheckEvent>)
            .handle(PlayerLoginCheckEvent(UUID.randomUUID(), "Steve"))
            .toCompletableFuture().get(5, TimeUnit.SECONDS)
        assertTrue(seen)
    }
}
