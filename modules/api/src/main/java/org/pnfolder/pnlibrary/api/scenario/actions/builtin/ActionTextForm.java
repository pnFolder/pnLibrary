package org.pnfolder.pnlibrary.api.scenario.actions.builtin;

import net.kyori.adventure.sound.Sound;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.config.ConfigSerializationContext;
import org.pnfolder.pnlibrary.api.config.ConfigTextParser;
import org.pnfolder.pnlibrary.api.scenario.actions.Action;

import java.util.Collections;
import java.util.Locale;

/**
 * An action written as one line. A plain line is a chat message; a line that starts with a known tag is that action:
 * {@code [message] text}, {@code [actionbar] text}, {@code [title] title | subtitle},
 * {@code [sound] key [volume] [pitch]}, {@code [command] command}. Any other bracket stays part of the message.
 */
public final class ActionTextForm implements ConfigTextParser<Action> {
    /** Creates the parser. */
    public ActionTextForm() {
    }

    @NotNull
    @Override
    public Action parse(@NotNull String text, @NotNull ConfigSerializationContext context) {
        return parse(text);
    }

    /** The action {@code line} stands for. */
    @NotNull
    public static Action parse(@NotNull String line) {
        int end = line.startsWith("[") ? line.indexOf(']') : -1;
        if (end > 0) {
            String tag = line.substring(1, end).toLowerCase(Locale.ROOT);
            String rest = line.substring(end + 1).trim();
            switch (tag) {
                case "message":
                    // Only the one space after the tag goes: indentation of a message is part of it.
                    String text = line.substring(end + 1);
                    return message(text.startsWith(" ") ? text.substring(1) : text);
                case "actionbar":
                    return new ActionBarAction(rest);
                case "title":
                    int bar = rest.indexOf('|');
                    return bar < 0 ? new TitleAction(rest)
                            : new TitleAction(rest.substring(0, bar).trim(), rest.substring(bar + 1).trim());
                case "sound":
                    return sound(rest);
                case "command":
                    return new CommandAction(rest);
                default:
                    break;
            }
        }
        return message(line);
    }

    private static Action message(String text) {
        return new MessageAction(Collections.singletonList(text));
    }

    private static Action sound(String rest) {
        String[] parts = rest.split("\\s+");
        if (parts[0].isEmpty() || parts.length > 3) {
            throw new IllegalArgumentException("Write a sound as: [sound] key [volume] [pitch]");
        }
        float volume = parts.length > 1 ? Float.parseFloat(parts[1]) : 1f;
        float pitch = parts.length > 2 ? Float.parseFloat(parts[2]) : 1f;
        return new SoundAction(parts[0], Sound.Source.MASTER, volume, pitch);
    }
}
