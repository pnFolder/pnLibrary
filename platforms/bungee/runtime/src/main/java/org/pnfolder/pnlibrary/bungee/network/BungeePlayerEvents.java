package org.pnfolder.pnlibrary.bungee.network;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.event.LoginEvent;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.runtime.PnLibrary;
import org.pnfolder.pnlibrary.core.events.player.LoginCheck;
import org.pnfolder.pnlibrary.core.events.player.PlayerLifecyclePublisher;

/** Publishes the portable player join and quit events from BungeeCord's native ones. */
public final class BungeePlayerEvents implements Listener {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final Plugin plugin;
    private final PnLibrary library;

    /** Creates a listener that publishes the events through {@code library}; {@code plugin} owns held logins. */
    public BungeePlayerEvents(@NotNull Plugin plugin, @NotNull PnLibrary library) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.library = Objects.requireNonNull(library, "library");
    }

    /** Publishes the join event once the player is logged in. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPostLogin(PostLoginEvent event) {
        PlayerLifecyclePublisher.joined(library, event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }

    /** Holds the login open until the portable login check has answered. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(LoginEvent event) {
        if (event.isCancelled()) {
            return;
        }
        CompletableFuture<Component> check = LoginCheck.start(library, event.getConnection().getUniqueId(),
                event.getConnection().getName());
        if (check == null) {
            return;
        }
        event.registerIntent(plugin);
        check.whenComplete((refusal, error) -> {
            try {
                if (refusal != null) {
                    event.setCancelled(true);
                    event.setCancelReason(TextComponent.fromLegacyText(LEGACY.serialize(refusal)));
                }
            } finally {
                event.completeIntent(plugin);
            }
        });
    }

    /** Publishes the quit event when the player leaves the proxy. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDisconnect(PlayerDisconnectEvent event) {
        PlayerLifecyclePublisher.left(library, event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }
}
