package org.pnfolder.pnlibrary.api.logging;

/** How a console card is colored. */
public enum CardColorMode {
    /** The library look: lavender frame, white labels, gray branches; mascot, values and status carry the tone. */
    STANDARD,

    /** The whole card in one color, for messages that must not be missed. */
    SOLID,

    /** Frame, mascot, branches and title in the tone's color, long detail text in white. */
    ALERT
}
