package org.pnfolder.pnlibrary.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.spi.platform.plugin.PlatformOwnership;

class LoggerTagTest {
    private final Object owner = new Object();

    private PlatformOwnership named(String name) {
        PlatformOwnership ownership = mock(PlatformOwnership.class);
        when(ownership.ownerDetails(owner)).thenReturn(Collections.singletonMap("name", name));
        return ownership;
    }

    @Test
    void pluginWritesOnlyItsName() {
        assertEquals("[pnMarket] ", LoggerTag.of(named("pnMarket"), owner, ""));
    }

    @Test
    void moduleNamedLikeThePluginWritesOnlyTheName() {
        assertEquals("[pnCases] ", LoggerTag.of(named("pnCases"), owner, "pncases"));
    }

    @Test
    void otherModuleJoinsWithAt() {
        assertEquals("[pnMarket@shop] ", LoggerTag.of(named("pnMarket"), owner, "shop"));
    }

    @Test
    void unknownPluginKeepsOldForm() {
        PlatformOwnership unknown = mock(PlatformOwnership.class);
        when(unknown.ownerDetails(owner)).thenReturn(Collections.emptyMap());
        assertEquals("[link] ", LoggerTag.of(unknown, owner, "link"));
    }
}
