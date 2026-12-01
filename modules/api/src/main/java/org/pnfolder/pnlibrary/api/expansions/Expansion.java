package org.pnfolder.pnlibrary.api.expansions;

import org.jetbrains.annotations.NotNull;

/**
 * A shared feature that pnLibrary starts, stops, and finally closes as one unit, in the manner of a PlaceholderAPI
 * expansion. Register it with {@link ExpansionManager#register}.
 *
 * <p>Extend {@link AbstractExpansion} rather than implementing this interface directly; it keeps {@link #getState}
 * consistent.
 */
public interface Expansion extends AutoCloseable {
    /** Identifier that is unique among registered expansions. */
    @NotNull
    String getId();

    /** Where the expansion is in its lifecycle. */
    @NotNull
    ExpansionState getState();

    /** Starts the expansion; does nothing when it is already enabled. A failure leaves it {@link ExpansionState#FAILED} and is rethrown. */
    void enable();

    /** Releases resources so that {@link #enable} can start the expansion again. */
    void disable();

    /**
     * Applies new settings without a stop in between: an enabled expansion stays {@link ExpansionState#ENABLED}, a
     * disabled or {@link ExpansionState#FAILED} one is started, a closed one is left alone. A failure leaves it
     * {@link ExpansionState#FAILED} and is rethrown.
     */
    default void reload() {
        disable();
        enable();
    }

    /** Disables the expansion for good. */
    @Override
    void close();
}
