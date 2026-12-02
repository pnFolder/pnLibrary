package org.pnfolder.pnlibrary.api.events.player;

import java.util.Objects;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.events.EventDescription;
import org.pnfolder.pnlibrary.api.events.ResultedEvent;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/**
 * Asked before a player is let in; the login waits for every listener, including waiting ones. Deny the result to
 * refuse the player with that message. Published on all platforms, only while somebody listens.
 *
 * <pre>{@code
 * events.on(PlayerLoginCheckEvent.class)
 *     .listenAsync(event -> accounts.load(event.getUniqueId()));
 * }</pre>
 */
@DispatchOnly(DispatchMode.ASYNC)
@EventDescription(purpose = "Игрок входит: можно дождаться загрузки данных и отказать",
        usage = "events.on(PlayerLoginCheckEvent.class).listenAsync(event -> ...)")
public final class PlayerLoginCheckEvent extends ResultedEvent<ResultedEvent.ComponentResult> {
    private final UUID uniqueId;
    private final String name;
    private volatile ResultedEvent.ComponentResult result = ResultedEvent.ComponentResult.allowed();

    /** A check for one login. */
    public PlayerLoginCheckEvent(@NotNull UUID uniqueId, @NotNull String name) {
        this.uniqueId = Objects.requireNonNull(uniqueId, "uniqueId");
        this.name = Objects.requireNonNull(name, "name");
    }

    /** Identity of the player who is logging in. */
    @NotNull
    public UUID getUniqueId() {
        return uniqueId;
    }

    /** Name of the player who is logging in. */
    @NotNull
    public String getName() {
        return name;
    }

    @NotNull
    @Override
    public ResultedEvent.ComponentResult getResult() {
        return result;
    }

    @Override
    public void setResult(@NotNull ResultedEvent.ComponentResult result) {
        this.result = Objects.requireNonNull(result, "result");
    }
}
