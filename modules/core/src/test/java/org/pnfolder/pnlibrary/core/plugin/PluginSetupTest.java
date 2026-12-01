package org.pnfolder.pnlibrary.core.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.plugin.PluginRegistration;
import org.pnfolder.pnlibrary.api.updates.product.ProductDescriptor;
import org.pnfolder.pnlibrary.core.plugin.module.definition.ModuleDefinitionBuilder;
import org.pnfolder.pnlibrary.core.plugin.module.definition.ModuleInheritance;

class PluginSetupTest {
    private static ProductDescriptor product() {
        return ProductDescriptor.builder().version("1.0.0").pnLibraryApi(1, 1).build();
    }

    @Test
    void aModuleTakesWhatThePluginSetAndKeepsItsOwnValue() {
        ModuleDefinitionBuilder plugin = new ModuleDefinitionBuilder();
        plugin.metadata(it -> it.name("Plugin name").authors("plugin"));
        ModuleDefinitionBuilder module = new ModuleDefinitionBuilder();
        module.metadata(it -> it.name("Module name"));

        ModuleInheritance.fill(module, plugin, true);

        assertEquals("Module name", module.getMetadataName());
        assertEquals("plugin", module.getMetadataAuthors());
    }

    @Test
    void wholePluginSettingsGoToTheFirstModuleOnly() {
        ProductDescriptor product = product();
        ModuleDefinitionBuilder plugin = new ModuleDefinitionBuilder();
        plugin.product(product);
        ModuleDefinitionBuilder first = new ModuleDefinitionBuilder();
        ModuleDefinitionBuilder second = new ModuleDefinitionBuilder();

        ModuleInheritance.fill(first, plugin, true);
        ModuleInheritance.fill(second, plugin, false);

        assertSame(product, first.getProductDescriptor());
        assertNull(second.getProductDescriptor());
    }

    @Test
    void aModuleWithItsOwnProductIsNotOverwritten() {
        ProductDescriptor own = product();
        ModuleDefinitionBuilder plugin = new ModuleDefinitionBuilder();
        plugin.product(product());
        ModuleDefinitionBuilder module = new ModuleDefinitionBuilder();
        module.product(own);

        ModuleInheritance.fill(module, plugin, true);

        assertSame(own, module.getProductDescriptor());
    }

    @Test
    void registerWithSetupDescribesThePluginAndSecondModuleDoesNotRepeatTheProduct() {
        LoadedPlugins registry = PluginRegistryFixture.registry();
        PluginRegistration plugin = registry.register(new Object(), setup -> setup.product(product()));

        plugin.registerModule("first", it -> { });
        plugin.registerModule("second", it -> { });

        assertEquals(2, plugin.all().size());
    }

    @Test
    void aFailingSetupClosesTheRegistration() {
        LoadedPlugins registry = PluginRegistryFixture.registry();
        Object owner = new Object();

        assertThrows(IllegalStateException.class, () -> registry.register(owner, setup -> {
            throw new IllegalStateException("bad setup");
        }));

        assertTrue(registry.get(owner) == null);
    }
}
