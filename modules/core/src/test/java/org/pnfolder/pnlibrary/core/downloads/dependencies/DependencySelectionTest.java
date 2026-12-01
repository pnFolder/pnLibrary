package org.pnfolder.pnlibrary.core.downloads.dependencies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class DependencySelectionTest {
    private final MissingDependency vault = new MissingDependency("Vault", "1.7.0", null,
        Arrays.asList(URI.create("https://example.org/Vault.jar")));
    private final MissingDependency luck = new MissingDependency("LuckPerms", "5.4.0", null,
        Arrays.asList(URI.create("https://example.org/LuckPerms.jar")));
    private final MissingDependency essentials = new MissingDependency("Essentials", "2.20.0", null,
        Arrays.asList(URI.create("https://example.org/Essentials.jar"))).withRequired(false);
    private final List<MissingDependency> all = Arrays.asList(vault, luck, essentials);

    @Test
    void nothingAfterTheCodeMeansTheRequiredOnes() {
        assertEquals(Arrays.asList(vault, luck), DependencySelection.pick(all, Collections.<String>emptyList()));
    }

    @Test
    void optionalMeansTheOptionalOnes() {
        assertEquals(Arrays.asList(essentials), DependencySelection.pick(all, Arrays.asList("optional")));
    }

    @Test
    void allMeansEverything() {
        assertEquals(all, DependencySelection.pick(all, Arrays.asList("ALL")));
    }

    @Test
    void namesChooseOnlyThosePluginsWhateverTheCase() {
        assertEquals(Arrays.asList(essentials, vault), DependencySelection.pick(all, Arrays.asList("essentials", "VAULT")));
    }

    @Test
    void anUnknownNameIsRefusedAndTheChoicesAreListed() {
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
            () -> DependencySelection.pick(all, Arrays.asList("Nope")));

        assertTrue(refused.getMessage().contains("Nope"), refused.getMessage());
        assertTrue(refused.getMessage().contains("Vault"), refused.getMessage());
    }
}
