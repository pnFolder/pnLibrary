package org.pnfolder.pnlibrary.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.chat.style.ChatPalette;
import org.pnfolder.pnlibrary.api.chat.style.ChatTone;
import org.pnfolder.pnlibrary.api.logging.CardTree;
import org.pnfolder.pnlibrary.api.logging.ConsoleCardBuilder;
import org.pnfolder.pnlibrary.api.logging.LogLevel;
import org.pnfolder.pnlibrary.api.platform.PlatformType;
import org.pnfolder.pnlibrary.api.plugin.ModuleContext;
import org.pnfolder.pnlibrary.api.plugin.ModuleId;
import org.pnfolder.pnlibrary.api.plugin.metadata.PluginMetadata;
import org.pnfolder.pnlibrary.core.plugin.LoadedPlugins;
import org.pnfolder.pnlibrary.core.plugin.PluginRegistryFixture;
import org.pnfolder.pnlibrary.core.plugin.module.ModuleMessages;
import org.pnfolder.pnlibrary.core.text.ConsoleStyle;

class ModuleConsoleCardTest {
    private final TestPlatform platform = new TestPlatform("pnAuth");
    private final ModuleMessages messages = new ModuleMessages(this,
        new PluginMetadata(ModuleId.of("pnauth"), "pnAuth", "1.3.3", "pnFolder",
            PlatformType.VELOCITY, "Velocity", "21", 21),
        new ModuleLogging(platform, platform, platform, platform));

    @Test
    void aMinimalCardHasOnlyTheFrameAndItsOwnBlocks() {
        messages.card("МОЙ БЛОК").section("Инфо").item("Привет").show();

        assertEquals(Arrays.asList("",
            "          ━━━━━━━━━━━ МОЙ БЛОК ━━━━━━━━━━━",
            "            ┌ Инфо",
            "              └ Привет",
            "          ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
            ""), plain(platform.lines));
    }

    @Test
    void connectorsFollowNeighboursAndTheOwnerComesFromTheModule() {
        List<String> lines = plain(messages.card("X")
            .owner("x.x", "проблемы")
            .detail("Конфиг", "config.yml").detail("Прокси", "velocity.toml")
            .detail("Очень длинная подпись строки номер три", 3)
            .blank()
            .detail("Одна", null)
            .tree(CardTree.of("Корень", CardTree.of("Ветка").leaves("а", "б"), CardTree.of("Конец")))
            .support()
            .render());
        String text = String.join("\n", lines);

        assertTrue(text.contains("( x.x )     pnAuth@pnauth 1.3.3"), text);
        assertTrue(text.contains("┌ Конфиг") && text.contains("├ Прокси") && text.contains("└ Очень"), text);
        assertEquals(column(lines, "config.yml"), column(lines, "velocity.toml"), text);
        assertTrue(text.contains("└ Одна"), text);
        assertTrue(text.contains("│ └ б") && text.contains("└ Конец"), text);
        assertTrue(text.contains("Вопросы и ошибки: https://"), text);
    }

    @Test
    void longTextWrapsUnderItsBranch() {
        String longText = String.join(" ", Collections.nCopies(30, "слово"));
        List<String> lines = plain(messages.card("X").section("S").item(longText).item("конец")
            .tree(CardTree.of("root", CardTree.of(longText), CardTree.of("z"))).render());

        assertEquals(4, lines.stream().filter(line -> line.startsWith("              │ слово")).count(), lines.toString());
        assertTrue(lines.stream().allMatch(line -> line.length() < 100), lines.toString());
    }

    @Test
    void aSolidCardIsOneColorIncludingTheCallersText() {
        String red = ConsoleStyle.color(NamedTextColor.RED);
        List<String> lines = messages.card(ChatTone.FAILURE, "ОШИБКА")
            .owner("x.x", "стоп")
            .detail("a", "b").section("s").item("i").tree(CardTree.of("t").child("c"))
            .line(Component.text("зелёная", NamedTextColor.GREEN))
            .divider("d").support().status("конец")
            .solid()
            .render();

        for (String line : lines) {
            if (line.isEmpty()) {
                continue;
            }
            assertTrue(line.startsWith(red), line);
            String rest = line.replace(red, "").replace(ConsoleStyle.BOLD, "").replace(ConsoleStyle.RESET, "");
            assertTrue(rest.indexOf('§') < 0, line);
        }
        assertTrue(lines.get(1).contains(ConsoleStyle.BOLD + "ОШИБКА"));
        assertTrue(lines.stream().anyMatch(
            line -> line.startsWith(red + ConsoleStyle.BOLD) && line.contains("■ конец")));
    }

    @Test
    void standardAndAlertColorFrameAndDetailTextDifferently() {
        String red = ConsoleStyle.color(ChatPalette.DANGER);
        String white = ConsoleStyle.color(ChatPalette.TEXT);
        ConsoleCardBuilder card = messages.card(ChatTone.FAILURE, "T").item("текст");

        List<String> standard = card.render();
        assertTrue(standard.get(1).startsWith(ConsoleStyle.THEME.border));
        assertTrue(standard.get(2).startsWith(ConsoleStyle.color(ChatPalette.SOFT)));

        List<String> alert = card.alert().render();
        assertTrue(alert.get(1).startsWith(red));
        assertTrue(alert.get(2).startsWith(red) && alert.get(2).contains(white + "текст"), alert.get(2));

        List<String> recolored = card.color(NamedTextColor.GREEN).render();
        assertTrue(recolored.get(1).startsWith(ConsoleStyle.color(NamedTextColor.GREEN)));
    }

    @Test
    void aRegisteredModuleBuildsCardsAndRecordsQuietly() {
        LoadedPlugins registry = PluginRegistryFixture.builder()
            .logging(new ModuleLogging(platform, platform, platform, platform)).build();
        ModuleContext context = registry.register(new Object()).registerModule("auth", plugin ->
            plugin.metadata(metadata -> metadata.name("pnAuth").version("1.3.3")));
        platform.lines.clear();

        context.getMessages().card(ChatTone.WARNING, "T")
            .record(LogLevel.WARNING, "routing problem")
            .owner("o.o", null)
            .send();

        assertTrue(plain(platform.lines).stream().anyMatch(line -> line.contains("pnAuth@auth 1.3.3")));
        assertTrue(platform.lines.stream().noneMatch(line -> line.contains("routing problem")));
        context.close();
    }

    private static int column(List<String> lines, String value) {
        return lines.stream().filter(line -> line.contains(value)).findFirst().get().indexOf(value);
    }

    private static List<String> plain(List<String> lines) {
        return lines.stream().map(line -> line.replaceAll("§[0-9a-fk-or]", "")).collect(Collectors.toList());
    }
}
