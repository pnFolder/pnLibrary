package org.pnfolder.pnlibrary.core.downloads.dependencies;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.downloads.DownloadRegistration;
import org.pnfolder.pnlibrary.api.downloads.DownloadSnapshot;
import org.pnfolder.pnlibrary.api.downloads.DownloadState;
import org.pnfolder.pnlibrary.api.version.SemanticVersion;

/**
 * The missing dependencies of one plugin. {@link #getCode()} stays the same until every plugin of the group is
 * installed or downloaded, so the administrator can install some of them now and the rest later.
 */
public final class MissingGroup {
    private final String owner;
    private final String code;
    private final List<MissingDependency> items;
    private final Map<String, DownloadRegistration> registrations;
    private final Set<String> automatic;

    /** Creates a group whose plugins with a direct link share {@code registration} (null when none has a link). */
    public MissingGroup(@NotNull String owner, @NotNull String code, @NotNull List<MissingDependency> items,
                        @Nullable DownloadRegistration registration) {
        this(owner, code, items, registrationsOf(items, registration), Collections.<String>emptySet());
    }

    /**
     * Creates a group. {@code registrations} holds the download of each plugin that has a file, by plugin name;
     * {@code automatic} names the plugins the library downloads by itself.
     */
    public MissingGroup(@NotNull String owner, @NotNull String code, @NotNull List<MissingDependency> items,
                        @NotNull Map<String, DownloadRegistration> registrations, @NotNull Set<String> automatic) {
        this.owner = Objects.requireNonNull(owner, "owner");
        this.code = Objects.requireNonNull(code, "code");
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.registrations = new HashMap<>(registrations);
        this.automatic = new HashSet<>(automatic);
    }

    /** The key of a plugin in the maps of a group: its name without regard to case. */
    public static @NotNull String key(@NotNull String plugin) {
        return plugin.toLowerCase(Locale.ROOT);
    }

    private static Map<String, DownloadRegistration> registrationsOf(List<MissingDependency> items,
                                                                    DownloadRegistration registration) {
        Map<String, DownloadRegistration> all = new HashMap<>();
        for (MissingDependency item : items) {
            if (registration != null && !item.getSources().isEmpty()) {
                all.put(key(item.getPlugin()), registration);
            }
        }
        return all;
    }

    /** The plugin that needs them. */
    public @NotNull String getOwner() {
        return owner;
    }

    /** The code the administrator types to install them. */
    public @NotNull String getCode() {
        return code;
    }

    /** The missing plugins. */
    public @NotNull List<MissingDependency> getItems() {
        return items;
    }

    /** Whether the library can download at least one of them itself. */
    public boolean getInstallable() {
        return !registrations.isEmpty();
    }

    /** Whether the library can download this plugin: it has a file for this server. */
    public boolean canInstall(@NotNull MissingDependency item) {
        return registrations.containsKey(key(item.getPlugin()));
    }

    /** Whether the library downloads this plugin by itself, without the administrator typing anything. */
    public boolean isAutomatic(@NotNull MissingDependency item) {
        return canInstall(item) && automatic.contains(key(item.getPlugin()));
    }

    /** The same group, with the code and downloads it has, showing only {@code shown}. */
    public @NotNull MissingGroup limitedTo(@NotNull List<MissingDependency> shown) {
        return new MissingGroup(owner, code, shown, registrations, automatic);
    }

    /** The same group with new downloads for the same plugins, keeping the code the administrator may have seen. */
    public @NotNull MissingGroup renewed(@NotNull List<MissingDependency> newItems,
                                         @NotNull Map<String, DownloadRegistration> newRegistrations,
                                         @NotNull Set<String> newAutomatic) {
        return new MissingGroup(owner, code, newItems, newRegistrations, newAutomatic);
    }

    /** The plugins still to be dealt with: not on the server in a fitting version and not downloaded yet. */
    public @NotNull List<MissingDependency> remaining(@NotNull Map<String, String> installed) {
        List<MissingDependency> left = new ArrayList<>();
        for (MissingDependency item : items) {
            if (!isInstalled(item, installed) && !isDownloaded(item)) {
                left.add(item);
            }
        }
        return left;
    }

    private boolean isInstalled(MissingDependency item, Map<String, String> installed) {
        for (Map.Entry<String, String> entry : installed.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(item.getPlugin())) {
                SemanticVersion version = SemanticVersion.tryParse(entry.getValue());
                SemanticVersion minimum = SemanticVersion.tryParse(item.getMinimum());
                return version != null && (minimum == null || version.compareTo(minimum) >= 0);
            }
        }
        return false;
    }

    private boolean isDownloaded(MissingDependency item) {
        DownloadRegistration registration = registrations.get(key(item.getPlugin()));
        if (registration == null) {
            return false;
        }
        for (DownloadSnapshot snapshot : registration.snapshots()) {
            if (snapshot.getKey().equalsIgnoreCase("dependency:" + item.getPlugin())
                && snapshot.getState() == DownloadState.STAGED) {
                return true;
            }
        }
        return false;
    }

    /** Downloads the files of {@code chosen} now; those without a direct link are left to the administrator. */
    public @NotNull CompletionStage<List<DownloadSnapshot>> install(@NotNull List<MissingDependency> chosen) {
        Set<DownloadRegistration> started = new LinkedHashSet<>();
        for (MissingDependency item : chosen) {
            DownloadRegistration registration = registrations.get(key(item.getPlugin()));
            if (registration != null) {
                started.add(registration);
            }
        }
        if (started.isEmpty()) {
            throw new IllegalArgumentException("У выбранных нет прямой ссылки: скачайте их по ссылкам из /pn deps");
        }
        List<CompletableFuture<List<DownloadSnapshot>>> parts = new ArrayList<>();
        for (DownloadRegistration registration : started) {
            parts.add(registration.downloadNow().toCompletableFuture());
        }
        return CompletableFuture.allOf(parts.toArray(new CompletableFuture<?>[0])).thenApply(done -> {
            List<DownloadSnapshot> all = new ArrayList<>();
            for (CompletableFuture<List<DownloadSnapshot>> part : parts) {
                all.addAll(part.join());
            }
            return all;
        });
    }
}
