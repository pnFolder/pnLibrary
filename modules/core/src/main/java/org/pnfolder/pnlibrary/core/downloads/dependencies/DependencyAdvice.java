package org.pnfolder.pnlibrary.core.downloads.dependencies;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/** What the administrator does to get the missing plugins, worded the same in the console, in chat and in the menu. */
public final class DependencyAdvice {
    private DependencyAdvice() {
    }

    /**
     * The steps for the plugins {@code shown} of {@code group}: what the library downloads by itself, the commands for
     * those it downloads on request (all required, all optional, or only some by name), where to put by hand the jar
     * of a plugin without a direct link, and the restart. {@code commandPrefix} is the command up to the code, such as
     * {@code pn deps install }.
     */
    @NotNull
    public static List<String> steps(@NotNull MissingGroup group, @NotNull List<MissingDependency> shown,
                                     @NotNull String commandPrefix) {
        List<MissingDependency> byItself = new ArrayList<>();
        List<MissingDependency> required = new ArrayList<>();
        List<MissingDependency> optional = new ArrayList<>();
        List<MissingDependency> byHand = new ArrayList<>();
        for (MissingDependency item : shown) {
            (group.isAutomatic(item) ? byItself : !group.canInstall(item) ? byHand
                : item.getRequired() ? required : optional).add(item);
        }
        String command = commandPrefix + group.getCode();
        boolean named = (byItself.isEmpty() ? 0 : 1) + (required.isEmpty() ? 0 : 1) + (optional.isEmpty() ? 0 : 1) > 1;
        List<String> steps = new ArrayList<>();
        if (!byItself.isEmpty()) {
            steps.add((named ? "Скачиваются сами: " : "Скачиваю сам: ") + plugins(byItself));
        }
        if (!required.isEmpty()) {
            steps.add(named ? "Обязательные: вставь в консоль: " + command : "Вставь в консоль: " + command);
        }
        if (!optional.isEmpty()) {
            steps.add(named ? "Необязательные: вставь в консоль: " + command + " " + DependencySelection.OPTIONAL
                : "Вставь в консоль: " + command + " " + DependencySelection.OPTIONAL);
        }
        if (required.size() + optional.size() > 1) {
            steps.add("Выборочно: " + command + " " + firstNames(required, optional));
        }
        if (!required.isEmpty() && !optional.isEmpty()) {
            steps.add("Всё сразу: " + command + " " + DependencySelection.ALL);
        }
        for (MissingDependency item : byHand) {
            steps.add("Скачай " + item.getPlugin() + " и положи .jar в plugins");
        }
        steps.add("Перезапусти сервер");
        return steps;
    }

    private static String plugins(List<MissingDependency> items) {
        List<String> names = new ArrayList<>();
        for (MissingDependency item : items) {
            names.add(item.getPlugin());
        }
        return String.join(", ", names);
    }

    private static String firstNames(List<MissingDependency> required, List<MissingDependency> optional) {
        List<MissingDependency> all = new ArrayList<>(required);
        all.addAll(optional);
        return plugins(all.subList(0, 2)).replace(", ", " ");
    }
}
