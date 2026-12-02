package org.pnfolder.pnlibrary.core.text;

import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.chat.style.ChatPalette;
import org.pnfolder.pnlibrary.api.chat.style.ChatTone;
import org.pnfolder.pnlibrary.console.ConsoleTheme;

/**
 * Console text styling: legacy section-sign sequences of each color's nearest legacy color, which every console
 * shows, including Windows terminals and 1.8 servers, and the one {@link ConsoleTheme} of every pnLibrary console card.
 *
 * <p>The sequences come from Adventure's legacy serializer, so console cards and downsampled chat always agree.
 */
public final class ConsoleStyle {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final String PROBE = "|";
    private static final Pattern STYLES = Pattern.compile(LegacyComponentSerializer.SECTION_CHAR + "[0-9a-fk-orxA-FK-ORX]");

    /** Turns bold on until the next color or {@link #RESET}. */
    public static final String BOLD = format(Component.text(PROBE).decorate(TextDecoration.BOLD));

    /** Turns underline on until the next color or {@link #RESET}. */
    public static final String UNDERLINE = format(Component.text(PROBE).decorate(TextDecoration.UNDERLINED));

    public static final String RESET = LegacyComponentSerializer.SECTION_CHAR + "r";

    /** Every card: lavender borders, white labels and text, gray connectors; values follow the tone. */
    public static final ConsoleTheme THEME = theme(ChatPalette.TEXT);

    private ConsoleStyle() {
    }

    /** {@link #THEME} whose mascot, values and status line carry the tone's color, such as green for success. */
    public static @NotNull ConsoleTheme theme(@NotNull ChatTone tone) {
        return theme(tone.getColor());
    }

    /** {@link #theme(ChatTone)} with any accent color. */
    public static @NotNull ConsoleTheme theme(@NotNull TextColor accent) {
        return new ConsoleTheme(color(ChatPalette.ACCENT), color(accent), color(ChatPalette.TEXT),
            color(ChatPalette.SOFT), RESET, color(ChatPalette.SOFT), BOLD);
    }

    /** The whole card in the tone's color. */
    public static @NotNull ConsoleTheme solid(@NotNull ChatTone tone) {
        return solid(tone.getColor());
    }

    /** The whole card in {@code color}. */
    public static @NotNull ConsoleTheme solid(@NotNull TextColor color) {
        String code = color(color);
        return new ConsoleTheme(code, code, code, code, RESET, code, BOLD);
    }

    /** Frame, mascot, branches and title in the tone's color, detail text in white. */
    public static @NotNull ConsoleTheme alert(@NotNull ChatTone tone) {
        return alert(tone.getColor());
    }

    /** {@link #alert(ChatTone)} with any color. */
    public static @NotNull ConsoleTheme alert(@NotNull TextColor color) {
        String code = color(color);
        String white = color(ChatPalette.TEXT);
        return new ConsoleTheme(code, code, white, code, RESET, white, BOLD);
    }

    /** The sequence that switches to the nearest legacy color of {@code color}. */
    public static @NotNull String color(@NotNull TextColor color) {
        return format(Component.text(PROBE, color));
    }

    /** {@code text} without any color or format sequences. */
    public static @NotNull String strip(@NotNull String text) {
        return STYLES.matcher(text).replaceAll("");
    }

    public static @NotNull String paint(@NotNull String text, @NotNull TextColor color) {
        return color(color) + text + RESET;
    }

    /** The style sequence the serializer writes in front of a one-character probe. */
    private static String format(Component probe) {
        String serialized = LEGACY.serialize(probe);
        return serialized.endsWith(PROBE) ? serialized.substring(0, serialized.length() - PROBE.length()) : serialized;
    }
}
