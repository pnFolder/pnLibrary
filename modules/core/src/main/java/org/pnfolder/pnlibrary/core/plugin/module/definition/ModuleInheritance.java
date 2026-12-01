package org.pnfolder.pnlibrary.core.plugin.module.definition;

import org.pnfolder.pnlibrary.api.dependencies.PluginDependency;

/**
 * Fills what a module did not set from what its plugin set; whatever the module set itself wins.
 *
 * <p>Updates, metrics, diagnostics, downloads, the remote policy and the product describe the whole plugin, so only
 * the first module of the plugin takes them: a second module taking the same update request would register the same
 * product twice.
 */
public final class ModuleInheritance {
    private ModuleInheritance() {
    }

    /** Copies into {@code module} what {@code plugin} set and the module left empty. */
    public static void fill(ModuleDefinitionBuilder module, ModuleDefinitionBuilder plugin, boolean firstModule) {
        for (PluginDependency dependency : plugin.getDependencies()) {
            addUnlessDeclared(module, dependency);
        }
        fillMetadata(module, plugin);
        if (!module.isPlaceholderApiSet() && plugin.isPlaceholderApiSet()) {
            module.setPlaceholderApiEnabled(plugin.isPlaceholderApiEnabled());
        }
        if (firstModule) {
            fillWholePlugin(module, plugin);
        }
    }

    /** A module that names the same plugin itself keeps its own declaration. */
    private static void addUnlessDeclared(ModuleDefinitionBuilder module, PluginDependency dependency) {
        try {
            module.depends(dependency);
        } catch (IllegalArgumentException alreadyDeclared) {
            // the module declared this plugin itself
        }
    }

    private static void fillMetadata(ModuleDefinitionBuilder module, ModuleDefinitionBuilder plugin) {
        if (module.getMetadataName() == null) {
            module.setMetadataName(plugin.getMetadataName());
        }
        if (module.getMetadataVersion() == null) {
            module.setMetadataVersion(plugin.getMetadataVersion());
        }
        if (module.getMetadataAuthors() == null) {
            module.setMetadataAuthors(plugin.getMetadataAuthors());
        }
        if (module.getMetadataDescription() == null) {
            module.setMetadataDescription(plugin.getMetadataDescription());
        }
    }

    private static void fillWholePlugin(ModuleDefinitionBuilder module, ModuleDefinitionBuilder plugin) {
        if (module.getUpdateRequest() == null && plugin.getUpdateRequest() != null) {
            module.updates(plugin.getUpdateRequest());
        }
        if (module.getProductDescriptor() == null && plugin.getProductDescriptor() != null) {
            module.product(plugin.getProductDescriptor());
        }
        if (module.getDiagnosticContainer() == null && plugin.getDiagnosticContainer() != null) {
            module.diagnostics(plugin.getDiagnosticsDirectory(), plugin.getDiagnosticContainer());
        }
        if (module.getRemotePolicy() == null && plugin.getRemotePolicy() != null) {
            module.remotePolicy(plugin.getRemotePolicy());
        }
        if (module.getDownloadsRequest() == null && plugin.getDownloadsRequest() != null) {
            module.downloads(plugin.getDownloadsRequest());
        }
        ModuleMetricsDefinition metrics = module.getMetrics();
        if (!metrics.isEnabled() && metrics.getProviders().isEmpty() && metrics.getConfigurers().isEmpty()) {
            module.useMetrics(plugin.getMetrics());
        }
    }
}
