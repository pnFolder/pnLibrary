package org.pnfolder.pnlibrary.core.logging;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.chat.style.ChatPalette;
import org.pnfolder.pnlibrary.api.chat.style.ChatTone;
import org.pnfolder.pnlibrary.api.logging.CardColorMode;
import org.pnfolder.pnlibrary.api.logging.CardTree;
import org.pnfolder.pnlibrary.api.logging.ConsoleCardBuilder;
import org.pnfolder.pnlibrary.api.logging.LogLevel;
import org.pnfolder.pnlibrary.api.logging.PnLogger;
import org.pnfolder.pnlibrary.api.plugin.metadata.PluginMetadata;
import org.pnfolder.pnlibrary.api.runtime.PnLibraryIdentity;
import org.pnfolder.pnlibrary.console.ConsoleCard;
import org.pnfolder.pnlibrary.console.ConsoleTheme;
import org.pnfolder.pnlibrary.console.ConsoleTree;
import org.pnfolder.pnlibrary.core.text.ConsoleStyle;
import org.pnfolder.pnlibrary.spi.platform.logging.PlatformLogging;

/** Remembers the blocks of a plugin's card and draws them once the color mode is known. */
final class ModuleConsoleCard implements ConsoleCardBuilder {
    private final PlatformLogging logging;
    private final Object owner;
    private final PluginMetadata metadata;
    private final PnLogger logger;
    private final ChatTone tone;
    private final String title;
    /** Each block gets the card and a filter that removes the caller's own colors where the mode requires it. */
    private final List<BiConsumer<ConsoleCard.Builder, UnaryOperator<String>>> blocks = new ArrayList<>();
    private CardColorMode mode = CardColorMode.STANDARD;
    private TextColor color;

    ModuleConsoleCard(PlatformLogging logging, Object owner, PluginMetadata metadata, PnLogger logger,
                      @Nullable ChatTone tone, String title) {
        this.logging = logging;
        this.owner = owner;
        this.metadata = metadata;
        this.logger = logger;
        this.tone = tone;
        this.title = required(title);
    }

    @Override
    public @NotNull ConsoleCardBuilder style(@NotNull CardColorMode value) {
        mode = Objects.requireNonNull(value, "mode");
        return this;
    }

    @Override
    public @NotNull ConsoleCardBuilder color(@NotNull TextColor value) {
        color = Objects.requireNonNull(value, "color");
        return this;
    }

    @Override
    public @NotNull ConsoleCardBuilder mascot(@NotNull String face, @NotNull String headline,
                                              @Nullable String subtitle) {
        required(face);
        required(headline);
        return add((card, clean) -> card.mascot(clean.apply(face), clean.apply(headline),
            subtitle == null ? null : clean.apply(subtitle)));
    }

    @Override
    public @NotNull ConsoleCardBuilder owner(@NotNull String face, @Nullable String subtitle) {
        return owner(face, metadata.getName(), metadata.getId().getValue(), metadata.getVersion(), subtitle);
    }

    @Override
    public @NotNull ConsoleCardBuilder owner(@NotNull String face, @NotNull String plugin, @Nullable String module,
                                             @Nullable String version, @Nullable String subtitle) {
        return mascot(face, ConsoleCard.label(required(plugin), module, version), subtitle);
    }

    @Override
    public @NotNull ConsoleCardBuilder detail(@NotNull String label, @Nullable Object value) {
        required(label);
        String shown = String.valueOf(value);
        return add((card, clean) -> card.detail(clean.apply(label), clean.apply(shown)));
    }

    @Override
    public @NotNull ConsoleCardBuilder section(@NotNull String text) {
        required(text);
        return add((card, clean) -> card.section(clean.apply(text)));
    }

    @Override
    public @NotNull ConsoleCardBuilder item(@NotNull String text) {
        required(text);
        return add((card, clean) -> card.item(clean.apply(text)));
    }

    @Override
    public @NotNull ConsoleCardBuilder tree(@NotNull CardTree tree) {
        Objects.requireNonNull(tree, "tree");
        return add((card, clean) -> card.tree(convert(tree, clean)));
    }

    @Override
    public @NotNull ConsoleCardBuilder line(@NotNull String text) {
        Objects.requireNonNull(text, "text");
        return add((card, clean) -> {
            for (String part : text.split("\r?\n", -1)) {
                card.line(clean.apply(part));
            }
        });
    }

    @Override
    public @NotNull ConsoleCardBuilder line(@NotNull Component component) {
        return line(LegacyComponentSerializer.legacySection().serialize(component));
    }

    @Override
    public @NotNull ConsoleCardBuilder divider(@NotNull String text) {
        required(text);
        return add((card, clean) -> card.divider(clean.apply(text)));
    }

    @Override
    public @NotNull ConsoleCardBuilder blank() {
        return add((card, clean) -> card.blank());
    }

    @Override
    public @NotNull ConsoleCardBuilder support() {
        return support(PnLibraryIdentity.SUPPORT_URL);
    }

    @Override
    public @NotNull ConsoleCardBuilder support(@NotNull String url) {
        required(url);
        return add((card, clean) -> card.support(clean.apply(url)));
    }

    @Override
    public @NotNull ConsoleCardBuilder status(@NotNull String text) {
        required(text);
        return add((card, clean) -> card.status(clean.apply(text)));
    }

    @Override
    public @NotNull List<String> render() {
        UnaryOperator<String> clean = mode == CardColorMode.SOLID
            ? ConsoleStyle::strip
            : UnaryOperator.identity();
        ConsoleCard.Builder card = ConsoleCard.builder(theme(), clean.apply(title));
        blocks.forEach(block -> block.accept(card, clean));
        return card.build().render();
    }

    @Override
    public void send() {
        render().forEach(line -> logging.console(owner, line));
    }

    @Override
    public @NotNull ConsoleCardBuilder record(@NotNull LogLevel level, @NotNull String summary) {
        logger.record(level, summary);
        return this;
    }

    private ConsoleTheme theme() {
        // A card without a tone has no state color: white values normally, the library accent when filled.
        TextColor chosen = color != null ? color : tone != null ? tone.getColor() : null;
        TextColor filled = chosen != null ? chosen : ChatPalette.ACCENT;
        switch (mode) {
            case SOLID:
                return ConsoleStyle.solid(filled);
            case ALERT:
                return ConsoleStyle.alert(filled);
            default:
                return chosen == null ? ConsoleStyle.THEME : ConsoleStyle.theme(chosen);
        }
    }

    private ConsoleCardBuilder add(BiConsumer<ConsoleCard.Builder, UnaryOperator<String>> block) {
        blocks.add(block);
        return this;
    }

    private static ConsoleTree convert(CardTree node, UnaryOperator<String> clean) {
        ConsoleTree.Builder tree = ConsoleTree.builder(clean.apply(node.getText()));
        node.getChildren().forEach(child -> tree.child(convert(child, clean)));
        return tree.build();
    }

    private static String required(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Card text must not be blank");
        }
        return value.trim();
    }
}
