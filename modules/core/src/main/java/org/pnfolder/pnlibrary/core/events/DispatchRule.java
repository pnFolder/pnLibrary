package org.pnfolder.pnlibrary.core.events;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/** Rejects a dispatch that the event's {@link DispatchOnly} does not allow. */
final class DispatchRule {
    private static final ClassValue<Set<DispatchMode>> ALLOWED = new ClassValue<Set<DispatchMode>>() {
        @Override
        protected Set<DispatchMode> computeValue(Class<?> type) {
            DispatchOnly only = type.getAnnotation(DispatchOnly.class);
            if (only == null && type.getSuperclass() != null) {
                return get(type.getSuperclass());
            }
            return only == null ? EnumSet.allOf(DispatchMode.class) : EnumSet.copyOf(Arrays.asList(only.value()));
        }
    };

    private DispatchRule() {}

    static void check(Event event, DispatchMode mode) {
        if (!ALLOWED.get(event.getClass()).contains(mode)) {
            throw new IllegalStateException(event.getEventName() + " may only be dispatched " + ALLOWED.get(event.getClass())
                    + " (@DispatchOnly), not " + mode);
        }
    }
}
