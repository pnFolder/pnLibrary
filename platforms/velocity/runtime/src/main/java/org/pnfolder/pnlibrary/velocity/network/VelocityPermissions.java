package org.pnfolder.pnlibrary.velocity.network;

import com.velocitypowered.api.permission.PermissionSubject;
import java.util.function.Function;
import net.kyori.adventure.util.TriState;

/** Velocity tells "denied" from "not set"; Adventure's {@link TriState} keeps that difference. */
final class VelocityPermissions {
    private VelocityPermissions() {
    }

    static Function<String, TriState> value(PermissionSubject subject) {
        return node -> switch (subject.getPermissionValue(node)) {
            case TRUE -> TriState.TRUE;
            case FALSE -> TriState.FALSE;
            default -> TriState.NOT_SET;
        };
    }
}
