package org.pnfolder.pnlibrary.api.audience;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.util.TriState;
import org.jetbrains.annotations.NotNull;

/**
 * Who may use something, as a config value. The permission node is fixed in code and shown in the comment
 * above the key, so the config only says how strictly it is checked:
 * <ul>
 *   <li>{@link #FALSE} - nobody;</li>
 *   <li>{@link #TRUE} - everybody, unless the permission is denied to them explicitly;</li>
 *   <li>{@link #PERMISSION} - only those who were granted the permission.</li>
 * </ul>
 */
public enum Access {
    FALSE,
    TRUE,
    PERMISSION;

    /** The answer for a permission value the platform gave; {@code NOT_SET} is allowed only by {@link #TRUE}. */
    public boolean allows(@NotNull TriState value) {
        if (this == FALSE) {
            return false;
        }
        return this == TRUE ? value != TriState.FALSE : value == TriState.TRUE;
    }

    public boolean allows(@NotNull Audience audience, @NotNull String permission) {
        return allows(AudienceExtensions.permissionValue(audience, permission));
    }
}
