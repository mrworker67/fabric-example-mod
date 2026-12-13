package dev.krypton.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a single-parameter method as an event handler.
 * Mirrors dev.krypton.event.Subscribe in the original jar.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Subscribe {
	int priority() default EventBus.PRIORITY_NORMAL;
}
