package org.pnfolder.pnlibrary.core.downloads.dependencies;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * Which plugins of a group an installation command means: nothing after the code is every required plugin,
 * {@code optional} the optional ones, {@code all} everything, and plugin names just those.
 */
public final class DependencySelection {
    public static final String ALL = "all";
    public static final String OPTIONAL = "optional";

    private DependencySelection() {
    }

    /** The chosen plugins among {@code remaining}; unknown words fail naming what can be chosen. */
    public static @NotNull List<MissingDependency> pick(@NotNull List<MissingDependency> remaining,
                                                        @NotNull List<String> words) {
        Set<MissingDependency> chosen = new LinkedHashSet<>();
        if (words.isEmpty()) {
            addWhere(chosen, remaining, true);
        }
        for (String word : words) {
            if (word.equalsIgnoreCase(ALL)) {
                chosen.addAll(remaining);
            } else if (word.equalsIgnoreCase(OPTIONAL)) {
                addWhere(chosen, remaining, false);
            } else {
                chosen.add(named(remaining, word));
            }
        }
        return new ArrayList<>(chosen);
    }

    /** The words that can follow the code, for completion and for the error text. */
    public static @NotNull List<String> choices(@NotNull List<MissingDependency> remaining) {
        List<String> choices = new ArrayList<>();
        choices.add(ALL);
        choices.add(OPTIONAL);
        for (MissingDependency item : remaining) {
            choices.add(item.getPlugin());
        }
        return choices;
    }

    private static void addWhere(Set<MissingDependency> chosen, List<MissingDependency> remaining, boolean required) {
        for (MissingDependency item : remaining) {
            if (item.getRequired() == required) {
                chosen.add(item);
            }
        }
    }

    private static MissingDependency named(List<MissingDependency> remaining, String word) {
        for (MissingDependency item : remaining) {
            if (item.getPlugin().equalsIgnoreCase(word) || item.getTitle().equalsIgnoreCase(word)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Такого плагина нет в списке: " + word + ". Можно: "
            + String.join(", ", choices(remaining)));
    }
}
