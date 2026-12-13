package dev.krypton.event;

import java.lang.reflect.Method;

/** One {@code @Subscribe} method bound to its owner instance. */
public record EventListener(Object owner, Method method, Class<?> eventType, int priority) {
}
