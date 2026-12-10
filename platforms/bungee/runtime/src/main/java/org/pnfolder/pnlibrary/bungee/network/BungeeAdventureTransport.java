package org.pnfolder.pnlibrary.bungee.network;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bungeecord.BungeeAudiences;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;

/** One Adventure provider for the library runtime, shared by every consumer's network player. */
public final class BungeeAdventureTransport {
    private static Plugin owner;
    private static BungeeAudiences audiences;
    private BungeeAdventureTransport() { }

    /** Binds transport creation to the library plugin, without touching the proxy during construction. */
    public static synchronized void configure(Plugin plugin) { owner = plugin; }

    static synchronized Audience audience(ProxiedPlayer player) {
        if (owner == null) throw new IllegalStateException("Bungee audience transport is not running");
        if (audiences == null) audiences = BungeeAudiences.create(owner);
        return audiences.player(player.getUniqueId());
    }

    /** Releases bossbar subscriptions and platform listeners together with the library. */
    public static synchronized void close() {
        BungeeBossBars.close();
        try { if (audiences != null) audiences.close(); }
        finally { audiences = null; owner = null; }
    }
}
