package org.pnfolder.pnlibrary.core.plugin.module;

import java.util.Objects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.chat.style.ChatTone;
import org.pnfolder.pnlibrary.api.logging.ConsoleCardBuilder;
import org.pnfolder.pnlibrary.api.plugin.metadata.PluginMetadata;
import org.pnfolder.pnlibrary.api.logging.LoggingService;
import org.pnfolder.pnlibrary.api.logging.MessageBox;
import org.pnfolder.pnlibrary.api.plugin.metadata.PluginMessages;

/** Plugin message helpers bound to one module owner. */
public final class ModuleMessages implements PluginMessages {
    private final Object owner;
    private final PluginMetadata metadata;
    private final LoggingService logging;

    public ModuleMessages(@NotNull Object owner, @NotNull PluginMetadata metadata, @NotNull LoggingService logging) {
        this.metadata = Objects.requireNonNull(metadata, "metadata");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.logging = Objects.requireNonNull(logging, "logging");
    }

    @Override
    public @NotNull MessageBox box(@NotNull String title) {
        if (title.trim().isEmpty()) {
            throw new IllegalArgumentException("Message box title must not be blank");
        }
        return logging.box(owner, title.trim());
    }

    @Override
    public @NotNull ConsoleCardBuilder card(@NotNull String title) {
        return newCard(null, title);
    }

    @Override
    public @NotNull ConsoleCardBuilder card(@NotNull ChatTone tone, @NotNull String title) {
        return newCard(Objects.requireNonNull(tone, "tone"), title);
    }

    private ConsoleCardBuilder newCard(@Nullable ChatTone tone, String title) {
        return logging.card(owner, metadata, tone, title);
    }
}
