package org.pnfolder.pnlibrary.bungee.network;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.bungeecord.BungeeComponentSerializer;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.connection.PendingConnection;
import net.md_5.bungee.api.connection.ProxiedPlayer;

/** Adventure text as BungeeCord components, keeping RGB colours, clicks and hovers. */
final class BungeeComponents {
    /** 1.16: the first protocol with RGB colours. */
    private static final int RGB_PROTOCOL = 735;

    private BungeeComponents() { }

    static BaseComponent[] of(CommandSender receiver, Component message) {
        PendingConnection connection = receiver instanceof ProxiedPlayer
                ? ((ProxiedPlayer) receiver).getPendingConnection() : null;
        boolean old = connection != null && connection.getVersion() < RGB_PROTOCOL;
        return (old ? BungeeComponentSerializer.legacy() : BungeeComponentSerializer.get()).serialize(message);
    }
}
