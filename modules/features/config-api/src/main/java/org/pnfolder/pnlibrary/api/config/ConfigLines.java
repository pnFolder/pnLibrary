package org.pnfolder.pnlibrary.api.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A text an administrator may write as one value or as a list with one line per item:
 *
 * <pre>{@code
 * saved: Saved.
 *
 * saved:
 *   - Saved.
 *   - Second line
 * }</pre>
 *
 * <p>Declare it as a field, {@code public ConfigLines saved = ConfigLines.of("Saved.");}, or read it from a free section
 * with {@link ConfigDocument#getLines}. The way it was written is kept when the file is rewritten; several lines are
 * written as a list. Immutable.
 */
public final class ConfigLines {
    private final List<String> lines;
    private final boolean list;

    private ConfigLines(List<String> lines, boolean list) {
        this.lines = Collections.unmodifiableList(lines);
        this.list = list;
    }

    /** One line per argument; a line break inside an argument starts a new line too. */
    @NotNull
    public static ConfigLines of(@NotNull String... lines) {
        return split(Arrays.asList(lines), lines.length != 1);
    }

    /**
     * Reads a parsed YAML value: a text, a list of lines, a number or a boolean. Nothing gives an empty text.
     *
     * @throws IllegalArgumentException for a section or a list holding sections or lists
     */
    @NotNull
    public static ConfigLines from(@Nullable Object value) {
        if (value instanceof ConfigLines) {
            return (ConfigLines) value;
        }
        if (value instanceof List) {
            List<String> items = new ArrayList<>();
            for (Object item : (List<?>) value) {
                items.add(item == null ? "" : scalar(item));
            }
            return split(items, true);
        }
        return split(Collections.singletonList(value == null ? "" : scalar(value)), false);
    }

    private static String scalar(Object value) {
        if (value instanceof java.util.Map || value instanceof Iterable) {
            throw new IllegalArgumentException("A text or a list of lines is expected, not " + value);
        }
        return value.toString();
    }

    private static ConfigLines split(List<String> source, boolean list) {
        List<String> lines = new ArrayList<>();
        for (String item : source) {
            lines.addAll(Arrays.asList(Objects.requireNonNull(item, "line").split("\r?\n", -1)));
        }
        return new ConfigLines(lines, list || lines.size() != 1);
    }

    /** All lines as one text joined by line breaks. */
    @NotNull
    public String joined() {
        return String.join("\n", lines);
    }

    /** The lines; a single value is one line, an empty list has none. */
    @NotNull
    public List<String> lines() {
        return lines;
    }

    /** Whether nothing would be shown. */
    public boolean isEmpty() {
        return joined().isEmpty();
    }

    /** The same form with every line changed, for example to fill in placeholders. */
    @NotNull
    public ConfigLines map(@NotNull UnaryOperator<String> change) {
        List<String> changed = new ArrayList<>();
        for (String line : lines) {
            changed.add(change.apply(line));
        }
        return split(changed, list);
    }

    /** The value written to YAML: a string, or a list of strings. */
    @NotNull
    public Object toYaml() {
        return list ? new ArrayList<>(lines) : lines.get(0);
    }

    /** Same as {@link #joined()}. */
    @Override
    @NotNull
    public String toString() {
        return joined();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ConfigLines
                && list == ((ConfigLines) other).list && lines.equals(((ConfigLines) other).lines);
    }

    @Override
    public int hashCode() {
        return lines.hashCode();
    }
}
