package org.pnfolder.pnlibrary.api.events.bus;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Restricts an {@link org.pnfolder.pnlibrary.api.events.Event} class to the listed dispatch modes. Without it the event
 * may be called both ways.
 *
 * <p>Use {@code @DispatchOnly(DispatchMode.SYNC)} for an event whose listeners touch the game world, and
 * {@code @DispatchOnly(DispatchMode.ASYNC)} for one that must never block the server thread. Calling the event the
 * other way throws {@link IllegalStateException} before any listener runs. Subclasses inherit the restriction unless
 * they declare their own.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DispatchOnly {
    /** The modes this event may be dispatched in. */
    DispatchMode[] value();
}
