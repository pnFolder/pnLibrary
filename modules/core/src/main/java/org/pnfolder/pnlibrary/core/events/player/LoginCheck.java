package org.pnfolder.pnlibrary.core.events.player;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.events.player.PlayerLoginCheckEvent;
import org.pnfolder.pnlibrary.api.runtime.PnLibrary;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Runs the portable login check for a platform that is holding a login open. */
public final class LoginCheck {
    private static final Component COULD_NOT_CHECK = Component.text("Не удалось проверить вход. Попробуйте ещё раз.");

    private LoginCheck() {
    }

    /**
     * Completes with the message to refuse the player with, or {@code null} to let them in; never fails. Returns
     * {@code null} itself when nobody listens, so the platform does not have to hold the login at all.
     */
    @Nullable
    public static CompletableFuture<Component> start(@NotNull PnLibrary library, @NotNull UUID uniqueId, @NotNull String name) {
        try {
            if (library.getEvents().getInspector().listeners(PlayerLoginCheckEvent.class).isEmpty()) {
                return null;
            }
            // A check that could not run refuses the login: a listener may be what keeps strangers out.
            return library.getEvents().callEventAsync(new PlayerLoginCheckEvent(uniqueId, name))
                    .toCompletableFuture()
                    .handle((event, error) -> error != null ? COULD_NOT_CHECK : refusal(event));
        } catch (IllegalStateException closed) {
            return null;
        }
    }

    private static Component refusal(PlayerLoginCheckEvent event) {
        if (event.isAllowed()) {
            return null;
        }
        Component reason = event.getDenyReason();
        return reason == null ? COULD_NOT_CHECK : reason;
    }
}
