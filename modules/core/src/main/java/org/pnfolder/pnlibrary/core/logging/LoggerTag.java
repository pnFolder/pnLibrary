package org.pnfolder.pnlibrary.core.logging;

import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.spi.platform.plugin.PlatformOwnership;

/** Start of a log line: {@code [plugin]} for the plugin itself and {@code [plugin@module]} for one of its modules. */
final class LoggerTag {
    private LoggerTag() {
    }

    static @NotNull String of(@NotNull PlatformOwnership ownership, @NotNull Object owner, @NotNull String module) {
        String plugin = ownership.ownerDetails(owner).get("name");
        if (plugin == null) {
            return module.isEmpty() ? "" : "[" + module + "] ";
        }
        boolean samePart = module.isEmpty() || module.equalsIgnoreCase(plugin);
        return samePart ? "[" + plugin + "] " : "[" + plugin + "@" + module + "] ";
    }
}
