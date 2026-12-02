package org.pnfolder.pnlibrary.api.plugin.metadata;

import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.chat.style.ChatTone;
import org.pnfolder.pnlibrary.api.logging.ConsoleCardBuilder;
import org.pnfolder.pnlibrary.api.logging.MessageBox;

/** Console message boxes bound to one plugin. */
public interface PluginMessages {
    /** Starts a console block titled {@code title}; nothing is printed until {@code show()}. */
    @NotNull
    MessageBox box(@NotNull String title);

    /**
     * Starts an empty free-form card in the neutral library look; nothing is printed until {@code send()}.
     * Unlike {@link #box(String)} it adds no blocks by itself.
     */
    default @NotNull ConsoleCardBuilder card(@NotNull String title) {
        throw new UnsupportedOperationException("Console cards are not supported here");
    }

    /** Starts an empty free-form card colored by {@code tone}. */
    default @NotNull ConsoleCardBuilder card(@NotNull ChatTone tone, @NotNull String title) {
        throw new UnsupportedOperationException("Console cards are not supported here");
    }
}
