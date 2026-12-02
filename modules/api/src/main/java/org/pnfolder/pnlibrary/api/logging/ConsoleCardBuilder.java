package org.pnfolder.pnlibrary.api.logging;

import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A free-form console card: a titled frame filled with any blocks in any order. No block is required.
 * Get one with {@code context.getMessages().card(title)}; nothing is printed until {@link #send()}.
 *
 * <p>Connectors are chosen from neighbours: consecutive {@code detail} rows form one table, consecutive
 * {@code item} rows form one list. A card may be rendered and sent more than once.
 *
 * <pre>{@code
 * context.getMessages().card(ChatTone.FAILURE, "ROUTING CHECK")
 *     .solid()
 *     .owner("x.x", "configuration problems")
 *     .blank()
 *     .detail("Config", "plugins/auth/config.yml")
 *     .section("How to fix", Arrays.asList("Use real server names", "Or enable limbo"))
 *     .status("The plugin keeps running")
 *     .send();
 * }</pre>
 */
public interface ConsoleCardBuilder {
    /** Chooses how the card is colored; the last call wins and applies to the whole card. */
    @NotNull ConsoleCardBuilder style(@NotNull CardColorMode mode);

    /** Same as {@code style(CardColorMode.SOLID)}. */
    default @NotNull ConsoleCardBuilder solid() {
        return style(CardColorMode.SOLID);
    }

    /** Same as {@code style(CardColorMode.ALERT)}. */
    default @NotNull ConsoleCardBuilder alert() {
        return style(CardColorMode.ALERT);
    }

    /** Replaces the tone's color; the console shows the nearest classic chat color. */
    @NotNull ConsoleCardBuilder color(@NotNull TextColor color);

    /** Adds a mascot with a headline; {@code face} may be given with or without parentheses. */
    default @NotNull ConsoleCardBuilder mascot(@NotNull String face, @NotNull String headline) {
        return mascot(face, headline, null);
    }

    /** Adds a mascot with a headline and a second line. */
    @NotNull ConsoleCardBuilder mascot(@NotNull String face, @NotNull String headline, @Nullable String subtitle);

    /** Adds the mascot headed by this module's own {@code plugin@module version}. */
    @NotNull ConsoleCardBuilder owner(@NotNull String face, @Nullable String subtitle);

    /** Adds the mascot headed by another {@code plugin@module version}; a {@code null} module is shown as main. */
    @NotNull ConsoleCardBuilder owner(@NotNull String face, @NotNull String plugin, @Nullable String module,
                                      @Nullable String version, @Nullable String subtitle);

    /** Adds one label and value row. */
    @NotNull ConsoleCardBuilder detail(@NotNull String label, @Nullable Object value);

    /** Adds one row per entry, in the map's order. */
    default @NotNull ConsoleCardBuilder details(@NotNull Map<String, ?> details) {
        for (Map.Entry<String, ?> entry : details.entrySet()) {
            detail(entry.getKey(), entry.getValue());
        }
        return this;
    }

    /** Adds a heading for the items that follow. */
    @NotNull ConsoleCardBuilder section(@NotNull String title);

    /** Adds a heading with its items. */
    default @NotNull ConsoleCardBuilder section(@NotNull String title, @NotNull Iterable<String> items) {
        return section(title).items(items);
    }

    /** Adds a list item; long text wraps under its branch. */
    @NotNull ConsoleCardBuilder item(@NotNull String text);

    /** Adds several list items. */
    default @NotNull ConsoleCardBuilder items(@NotNull Iterable<String> items) {
        for (String text : items) {
            item(text);
        }
        return this;
    }

    /** Adds a nested tree. */
    @NotNull ConsoleCardBuilder tree(@NotNull CardTree tree);

    /** Adds a free line of text. */
    @NotNull ConsoleCardBuilder line(@NotNull String text);

    /** Adds a free line that keeps its colors, except on a {@link CardColorMode#SOLID} card. */
    @NotNull ConsoleCardBuilder line(@NotNull Component component);

    /** Adds a titled divider. */
    @NotNull ConsoleCardBuilder divider(@NotNull String title);

    /** Adds an empty line. */
    @NotNull ConsoleCardBuilder blank();

    /** Adds the support block with the pnFolder support link. */
    @NotNull ConsoleCardBuilder support();

    /** Adds the support block with your own link. */
    @NotNull ConsoleCardBuilder support(@NotNull String url);

    /** Adds an emphasized status line; usually the last block. */
    @NotNull ConsoleCardBuilder status(@NotNull String text);

    /** The lines exactly as {@link #send()} prints them, color codes included. */
    @NotNull List<String> render();

    /** Prints the card to the server console, without log level prefixes of warnings or errors. */
    void send();

    /** Same as {@link #send()}, named like {@link MessageBox#show()}. */
    default void show() {
        send();
    }

    /**
     * Immediately stores a short summary of the event in the black box without printing anything, so a support
     * report shows what the card was about.
     */
    @NotNull ConsoleCardBuilder record(@NotNull LogLevel level, @NotNull String summary);
}
