package org.pnfolder.pnlibrary.core.downloads.dependencies;

import java.util.Objects;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.dependencies.PluginDependency;
import org.pnfolder.pnlibrary.api.dependencies.external.ExternalArtifact;
import org.pnfolder.pnlibrary.api.dependencies.external.ExternalPluginDependency;
import org.pnfolder.pnlibrary.api.downloads.DownloadPolicy;
import org.pnfolder.pnlibrary.api.downloads.DownloadRegistration;
import org.pnfolder.pnlibrary.api.downloads.DownloadSnapshot;
import org.pnfolder.pnlibrary.api.downloads.FileDownload;
import org.pnfolder.pnlibrary.api.downloads.FileDownloads;
import org.pnfolder.pnlibrary.api.logging.LogLevel;
import org.pnfolder.pnlibrary.api.runtime.PnLibraryIdentity;
import org.pnfolder.pnlibrary.common.lang.Attempt;
import org.pnfolder.pnlibrary.common.lang.Failures;
import org.pnfolder.pnlibrary.core.downloads.fetch.DownloadVerifier;
import org.pnfolder.pnlibrary.core.downloads.fetch.PluginJarVerifier;
import org.pnfolder.pnlibrary.spi.platform.logging.PlatformLogging;
import org.pnfolder.pnlibrary.spi.platform.plugin.PlatformOwnerMetadata;
import org.pnfolder.pnlibrary.spi.platform.plugin.PlatformPluginInventory;
import org.pnfolder.pnlibrary.spi.platform.lifecycle.PlatformReadiness;

/** Finds the plugin dependencies a plugin lacks, tells the administrator, and registers their download. */
public final class DependencyDownloads {
    private static final String DEPENDENCY_PREFIX = "dependency:";

    /** Registers the files of a request; the dependency downloads go through the service that owns the executor. */
    @FunctionalInterface
    public interface Registrar {
        /** Registers {@code request} for {@code owner}; every downloaded file is also checked by {@code verifier}. */
        @NotNull DownloadRegistration register(@NotNull Object owner, @NotNull FileDownloads request,
                                               @NotNull DownloadVerifier verifier);
    }

    private final PlatformOwnerMetadata ownership;
    private final PlatformPluginInventory inventory;
    private final PlatformReadiness readiness;
    private final PlatformLogging logging;
    private final DependencyDownloadRequestFactory requests;
    private final DependencyDownloadReporter reporter;
    private final DownloadedDependencyStore store;
    private final PluginJarVerifier jarVerifier;
    private final DependencyModules modules;
    private final MissingDependencies missing = new MissingDependencies();

    /** Creates the part that handles dependencies; every collaborator is built by the download service. */
    public DependencyDownloads(@NotNull PlatformOwnerMetadata ownership, @NotNull PlatformPluginInventory inventory,
                               @NotNull PlatformReadiness readiness, @NotNull PlatformLogging logging,
                               @NotNull DependencyDownloadRequestFactory requests,
                               @NotNull DependencyDownloadReporter reporter, @NotNull DownloadedDependencyStore store,
                               @NotNull PluginJarVerifier jarVerifier, @NotNull DependencyModules modules) {
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.readiness = Objects.requireNonNull(readiness, "readiness");
        this.logging = Objects.requireNonNull(logging, "logging");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.store = Objects.requireNonNull(store, "store");
        this.jarVerifier = Objects.requireNonNull(jarVerifier, "jarVerifier");
        this.modules = Objects.requireNonNull(modules, "modules");
    }

    /**
     * Registers the missing external {@code dependencies} through {@code registrar}, announces what is missing and
     * returns the registration; null when nothing can be downloaded.
     */
    public @Nullable DownloadRegistration register(@NotNull Object owner, @NotNull String module,
                                                   @NotNull List<? extends PluginDependency> dependencies,
                                                   @NotNull Registrar registrar) {
        modules.add(owner, module);
        Map<String, String> installed = installedPlugins(owner);
        readiness.whenServerReady(() -> confirmDownloaded(owner, installedPlugins(owner)));
        List<ExternalPluginDependency> lacking = requests.missing(dependencies, installed);
        Map<String, DownloadRegistration> registrations = new LinkedHashMap<>();
        Set<String> automatic = new LinkedHashSet<>();
        registerFiles(owner, lacking, installed, registrar, registrations, automatic);
        if (!lacking.isEmpty()) {
            announce(owner, lacking, registrations, automatic);
        }
        DownloadRegistration all = null;
        for (DownloadRegistration registration : new LinkedHashSet<>(registrations.values())) {
            all = CompositeDownloadRegistration.combine(all, registration);
        }
        return all;
    }

    /**
     * Every plugin to download on request gets its own registration, so the administrator can choose which; the
     * plugins the library downloads by itself share one, which keeps their report to a single card.
     */
    private void registerFiles(Object owner, List<ExternalPluginDependency> lacking, Map<String, String> installed,
                               Registrar registrar, Map<String, DownloadRegistration> registrations,
                               Set<String> automatic) {
        List<PluginDependency> byItself = new ArrayList<>();
        for (ExternalPluginDependency dependency : lacking) {
            if (requests.fileFor(dependency) == null) {
                continue;
            }
            if (dependency.getDownloadPolicy() == DownloadPolicy.MANUAL) {
                put(registrations, dependency, registerPart(owner, Collections.singletonList(dependency), installed,
                    registrar));
            } else {
                byItself.add(dependency);
            }
        }
        DownloadRegistration shared = registerPart(owner, byItself, installed, registrar);
        for (PluginDependency dependency : byItself) {
            put(registrations, dependency.getExternal(), shared);
            automatic.add(MissingGroup.key(dependency.getExternal().getPlugin()));
        }
    }

    private static void put(Map<String, DownloadRegistration> registrations, PluginDependency dependency,
                            @Nullable DownloadRegistration registration) {
        if (registration != null) {
            registrations.put(MissingGroup.key(dependency.getExternal().getPlugin()), registration);
        }
    }

    private @Nullable DownloadRegistration registerPart(Object owner, List<PluginDependency> part,
                                                        Map<String, String> installed, Registrar registrar) {
        DependencyDownloadRequest download = requests.create(part, installed);
        if (download == null) {
            return null;
        }
        return registrar.register(owner, download.getRequest(), (declaration, path) -> {
            ExternalPluginDependency requirement = download.getRequirements().get(declaration.getKey());
            if (requirement != null) {
                jarVerifier.verify(path, requirement);
            }
        });
    }

    /** Dependencies still missing, with the code that installs each group; what is on the server already is left out. */
    public @NotNull List<MissingGroup> groups() {
        return missing.pending(installedNow());
    }

    /**
     * Installs the plugins of the group with this {@code code} that {@code words} choose, see
     * {@link DependencySelection}; null when no pending group has the code. The code stays valid for the rest.
     */
    public @Nullable CompletionStage<List<DownloadSnapshot>> install(@NotNull String code, @NotNull List<String> words) {
        MissingGroup group = missing.find(code, installedNow());
        if (group == null) {
            return null;
        }
        return group.install(DependencySelection.pick(group.getItems(), words));
    }

    private Map<String, String> installedNow() {
        Map<String, String> installed = Failures.runCatchingNonFatal(inventory::installedPlugins).getOrNull();
        return installed == null ? Collections.<String, String>emptyMap() : installed;
    }

    /** Remembers the dependency files among {@code declarations} until a restart confirms them. */
    public void remember(@NotNull List<FileDownload> declarations) throws IOException {
        List<String> names = new ArrayList<>();
        for (FileDownload file : declarations) {
            if (file.getKey().startsWith(DEPENDENCY_PREFIX)) {
                names.add(file.getKey().substring(DEPENDENCY_PREFIX.length()));
            }
        }
        if (!names.isEmpty()) {
            store.record(names);
        }
    }

    /** Tells the administrator that the dependency files are staged; a failure of the report is logged. */
    public void reportStaged(@NotNull Object owner, @NotNull List<FileDownload> declarations) {
        Failures.runCatchingNonFatal(() -> {
            reporter.staged(owner, declarations);
            return null;
        }).onFailure(error -> logging.log(owner, LogLevel.ERROR, "Could not report the staged dependencies", error));
    }

    /** Tells the administrator that a dependency download failed; a failure of the report is logged. */
    public void reportFailure(@NotNull Object owner, @NotNull List<FileDownload> declarations,
                              @NotNull Throwable error) {
        boolean required = false;
        for (FileDownload declaration : declarations) {
            required |= declaration.getRequired();
        }
        LogLevel level = required ? LogLevel.ERROR : LogLevel.WARNING;
        Failures.runCatchingNonFatal(() -> {
            reporter.failure(owner, error, level);
            return null;
        }).onFailure(failure ->
            logging.log(owner, LogLevel.ERROR, "Could not report the failed dependency download", failure));
    }

    private Map<String, String> installedPlugins(Object owner) {
        Attempt<Map<String, String>> attempt = Failures.runCatchingNonFatal(inventory::installedPlugins);
        attempt.onFailure(error -> logging.log(owner, LogLevel.WARNING,
            "Could not read installed plugins; dependencies are treated as missing: " + error.getMessage()));
        Map<String, String> installed = attempt.getOrNull();
        return installed == null ? Collections.emptyMap() : installed;
    }

    private void announce(Object owner, List<ExternalPluginDependency> lacking,
                          Map<String, DownloadRegistration> registrations, Set<String> automatic) {
        List<MissingDependency> items = new ArrayList<>();
        for (boolean required : new boolean[] {true, false}) {
            for (ExternalPluginDependency dependency : lacking) {
                if (dependency.getRequired() == required) {
                    items.add(describe(dependency));
                }
            }
        }
        MissingGroup group = missing.add(ownerName(owner), items, registrations, automatic);
        Failures.runCatchingNonFatal(() -> {
            reporter.missing(owner, group);
            return null;
        }).onFailure(error -> logging.log(owner, LogLevel.ERROR, "Could not report the missing dependencies", error));
    }

    private MissingDependency describe(ExternalPluginDependency dependency) {
        ExternalArtifact file = requests.fileFor(dependency);
        List<URI> sources = new ArrayList<>();
        if (file != null) {
            sources.add(file.getUri());
            sources.addAll(file.getMirrors());
        }
        boolean several = dependency.getArtifacts().size() > 1;
        return new MissingDependency(dependency.getPlugin(), dependency.getMinimumVersion().toString(),
            dependency.getDownloadPage(), sources)
            .withTitle(dependency.getTitle())
            .withDescription(dependency.getDescription())
            .withRequired(dependency.getRequired())
            .withChecked(file != null && file.getSha256() != null)
            .withVariant(file != null && several ? file.getLabel() : null)
            .withNoFileForServer(file == null && !dependency.getArtifacts().isEmpty());
    }

    private String ownerName(Object owner) {
        Map<String, String> details = ownership.ownerDetails(owner);
        String name = details == null ? null : details.get("name");
        return name != null ? name : PnLibraryIdentity.NAME;
    }

    private void confirmDownloaded(Object owner, Map<String, String> installed) {
        try {
            List<DownloadedDependency> confirmed = store.consumeInstalled(installed);
            if (!confirmed.isEmpty()) {
                reporter.connected(owner, confirmed);
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
