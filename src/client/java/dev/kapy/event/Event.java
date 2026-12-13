package dev.kapy.event;

/** Marker for events dispatched on the {@link EventBus}. */
public interface Event {
	default boolean isCancelled() {
		return false;
	}
}
