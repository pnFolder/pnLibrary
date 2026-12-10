package org.pnfolder.pnlibrary.bungee.network;

import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

/**
 * Boss bars on BungeeCord. Adventure's BungeeCord provider changes one packet object and sends it again, but the proxy
 * writes packets later, so a new title turned into a second progress update. Here every change is a packet of its own.
 */
final class BungeeBossBars {
    private static final int ADD = 0;
    private static final int REMOVE = 1;
    private static final int HEALTH = 2;
    private static final int TITLE = 3;
    private static final int STYLE = 4;
    private static final int FLAGS = 5;
    /** 1.9: the first protocol with boss bars. */
    private static final int BOSS_BAR_PROTOCOL = 107;

    private static final Map<BossBar, Shown> BARS = new IdentityHashMap<>();

    private BungeeBossBars() { }

    static synchronized void show(ProxiedPlayer player, BossBar bar) {
        if (player.getPendingConnection().getVersion() < BOSS_BAR_PROTOCOL) {
            return;
        }
        Shown shown = BARS.get(bar);
        if (shown == null) {
            shown = new Shown();
            BARS.put(bar, shown);
            bar.addListener(shown);
        }
        if (shown.viewers.add(player)) {
            net.md_5.bungee.protocol.packet.BossBar packet = shown.packet(ADD);
            packet.setTitle(title(player, bar.name()));
            packet.setHealth(bar.progress());
            packet.setColor(bar.color().ordinal());
            packet.setDivision(bar.overlay().ordinal());
            packet.setFlags(flags(bar));
            send(player, packet);
        }
    }

    static synchronized void hide(ProxiedPlayer player, BossBar bar) {
        Shown shown = BARS.get(bar);
        if (shown == null || !shown.viewers.remove(player)) {
            return;
        }
        if (player.isConnected()) {
            send(player, shown.packet(REMOVE));
        }
        if (shown.viewers.isEmpty()) {
            BARS.remove(bar);
            bar.removeListener(shown);
        }
    }

    /** Removes every bar when the library stops. */
    static synchronized void close() {
        BARS.forEach((bar, shown) -> {
            shown.viewers.stream().filter(ProxiedPlayer::isConnected).forEach(player -> send(player, shown.packet(REMOVE)));
            bar.removeListener(shown);
        });
        BARS.clear();
    }

    private static void send(ProxiedPlayer player, net.md_5.bungee.protocol.packet.BossBar packet) {
        player.unsafe().sendPacket(packet);
    }

    private static TextComponent title(ProxiedPlayer player, Component name) {
        return new TextComponent(BungeeComponents.of(player, name));
    }

    private static byte flags(BossBar bar) {
        int bits = 0;
        for (BossBar.Flag flag : bar.flags()) {
            bits |= 1 << flag.ordinal();
        }
        return (byte) bits;
    }

    private static final class Shown implements BossBar.Listener {
        private final UUID id = UUID.randomUUID();
        private final Set<ProxiedPlayer> viewers = new LinkedHashSet<>();

        private net.md_5.bungee.protocol.packet.BossBar packet(int action) {
            return new net.md_5.bungee.protocol.packet.BossBar(id, action);
        }

        private void update(int action, BiPacket change) {
            synchronized (BungeeBossBars.class) {
                viewers.removeIf(player -> !player.isConnected());
                viewers.forEach(player -> {
                    net.md_5.bungee.protocol.packet.BossBar packet = packet(action);
                    change.apply(player, packet);
                    send(player, packet);
                });
            }
        }

        @Override public void bossBarNameChanged(BossBar bar, Component old, Component name) {
            update(TITLE, (player, packet) -> packet.setTitle(title(player, name)));
        }

        @Override public void bossBarProgressChanged(BossBar bar, float old, float progress) {
            update(HEALTH, (player, packet) -> packet.setHealth(progress));
        }

        @Override public void bossBarColorChanged(BossBar bar, BossBar.Color old, BossBar.Color color) {
            style(bar);
        }

        @Override public void bossBarOverlayChanged(BossBar bar, BossBar.Overlay old, BossBar.Overlay overlay) {
            style(bar);
        }

        @Override public void bossBarFlagsChanged(BossBar bar, Set<BossBar.Flag> added, Set<BossBar.Flag> removed) {
            update(FLAGS, (player, packet) -> packet.setFlags(flags(bar)));
        }

        private void style(BossBar bar) {
            update(STYLE, (player, packet) -> {
                packet.setColor(bar.color().ordinal());
                packet.setDivision(bar.overlay().ordinal());
            });
        }
    }

    private interface BiPacket {
        void apply(ProxiedPlayer player, net.md_5.bungee.protocol.packet.BossBar packet);
    }
}
