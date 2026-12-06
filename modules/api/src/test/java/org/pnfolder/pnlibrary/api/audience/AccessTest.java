package org.pnfolder.pnlibrary.api.audience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.util.TriState;
import org.junit.jupiter.api.Test;

class AccessTest {
    @Test
    void falseIsForNobodyAndPermissionNeedsAGrant() {
        for (TriState value : TriState.values()) {
            assertFalse(Access.FALSE.allows(value));
        }
        assertTrue(Access.PERMISSION.allows(TriState.TRUE));
        assertFalse(Access.PERMISSION.allows(TriState.NOT_SET));
        assertFalse(Access.PERMISSION.allows(TriState.FALSE));
    }

    @Test
    void trueLetsEveryoneInUnlessDeniedExplicitly() {
        assertTrue(Access.TRUE.allows(TriState.NOT_SET));
        assertTrue(Access.TRUE.allows(TriState.TRUE));
        assertFalse(Access.TRUE.allows(TriState.FALSE));
    }

    @Test
    void anAudienceWithoutPermissionsIsNotSet() {
        assertEquals(TriState.NOT_SET, AudienceExtensions.permissionValue(net.kyori.adventure.audience.Audience.empty(), "x"));
        assertTrue(Access.TRUE.allows(net.kyori.adventure.audience.Audience.empty(), "x"));
    }
}
