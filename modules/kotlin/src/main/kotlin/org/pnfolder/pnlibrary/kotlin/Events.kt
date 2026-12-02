package org.pnfolder.pnlibrary.kotlin

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.future.future
import org.pnfolder.pnlibrary.api.events.Event
import org.pnfolder.pnlibrary.api.events.bus.EventScope
import org.pnfolder.pnlibrary.api.events.listener.AsyncEventListener
import org.pnfolder.pnlibrary.api.events.listener.EventSubscription

/** Listens for events of type [E]: `scope.subscribe<PlayerBought> { event -> ... }`. */
public inline fun <reified E : Event> EventScope.subscribe(
    priority: Int = 0,
    ignoreDenied: Boolean = false,
    noinline listener: (E) -> Unit,
): EventSubscription = subscribe(E::class.java, priority, ignoreDenied, listener)

/**
 * A suspending listener the event waits for: `scope.subscribeSuspend<LoginCheck> { account = load(it.uniqueId) }`.
 *
 * There is no time limit, as on Velocity. Needs `kotlinx-coroutines-core` 1.7 or newer in the plugin.
 */
public inline fun <reified E : Event> EventScope.subscribeSuspend(
    priority: Int = 0,
    ignoreDenied: Boolean = false,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    noinline listener: suspend (E) -> Unit,
): EventSubscription = subscribeSuspending(E::class.java, priority, ignoreDenied, dispatcher, listener)

@PublishedApi
internal fun <E : Event> EventScope.subscribeSuspending(
    type: Class<E>,
    priority: Int,
    ignoreDenied: Boolean,
    dispatcher: CoroutineDispatcher,
    listener: suspend (E) -> Unit,
): EventSubscription {
    val coroutines = CoroutineScope(SupervisorJob() + dispatcher)
    return subscribeAsync(type, priority, ignoreDenied, AsyncEventListener<E> { event ->
        coroutines.future { listener(event) }
    })
}
