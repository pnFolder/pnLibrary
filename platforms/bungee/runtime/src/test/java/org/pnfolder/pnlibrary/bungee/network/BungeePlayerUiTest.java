package org.pnfolder.pnlibrary.bungee.network;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class BungeePlayerUiTest {
    @Test void forwardsTitlesAndBossBarsToTheSharedAdventureProvider() {
        Audience audience = mock(Audience.class);
        BungeeNetworkPlayer player = new BungeeNetworkPlayer(mock(ProxiedPlayer.class), audience);
        Title title = Title.title(Component.text("Login"), Component.empty());
        BossBar bar = BossBar.bossBar(Component.text("Waiting"), 1f, BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS);
        player.showTitle(title);
        player.clearTitle();
        player.showBossBar(bar);
        player.hideBossBar(bar);
        verify(audience).showTitle(title);
        verify(audience).clearTitle();
        verify(audience).showBossBar(bar);
        verify(audience).hideBossBar(bar);
    }
}
