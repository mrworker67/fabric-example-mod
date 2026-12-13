package dev.krypton.event;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reflection event bus, modelled on dev.krypton.event.EventBus in Krypton 5.9:
 * handlers are methods annotated with {@link Subscribe}; a module registers
 * itself while enabled and unregisters while disabled (see Module#setEnabled).
 */
public class EventBus {
	public static final int PRIORITY_HIGHEST = 200;
	public static final int PRIORITY_HIGH = 100;
	public static final int PRIORITY_NORMAL = 0;
	public static final int PRIORITY_LOW = -100;
	public static final int PRIORITY_LOWEST = -200;

	private static final Comparator<EventListener> PRIORITY_ORDER =
			Comparator.comparingInt(EventListener::priority).reversed();

	private static EventBus instance;

	private final Map<Class<?>, CopyOnWriteArrayList<EventListener>> handlersByEvent = new ConcurrentHashMap<>();
	private final Map<Object, List<EventListener>> handlersByListener = new ConcurrentHashMap<>();

	public EventBus() {
		instance = this;
	}

	public static EventBus getInstance() {
		return instance;
	}

	/** Convenience used by mixins: dispatch if an instance exists. */
	public static void post(Event event) {
		EventBus bus = instance;
		if (bus != null) {
			bus.dispatch(event);
		}
	}

	public void register(Object listener) {
		if (listener == null || handlersByListener.containsKey(listener)) {
			return;
		}
		List<EventListener> found = findHandlers(listener);
		if (found.isEmpty()) {
			return;
		}
		for (EventListener handler : found) {
			handlersByEvent
					.computeIfAbsent(handler.eventType(), t -> new CopyOnWriteArrayList<>())
					.add(handler);
		}
		for (CopyOnWriteArrayList<EventListener> list : handlersByEvent.values()) {
			list.sort(PRIORITY_ORDER);
		}
		handlersByListener.put(listener, found);
	}

	public void unregister(Object listener) {
		List<EventListener> found = handlersByListener.remove(listener);
		if (found == null) {
			return;
		}
		for (EventListener handler : found) {
			CopyOnWriteArrayList<EventListener> list = handlersByEvent.get(handler.eventType());
			if (list != null) {
				list.removeIf(h -> h.owner() == listener);
			}
		}
	}

	public void clear() {
		handlersByEvent.clear();
		handlersByListener.clear();
	}

	public void dispatch(Event event) {
		for (Map.Entry<Class<?>, CopyOnWriteArrayList<EventListener>> entry : handlersByEvent.entrySet()) {
			if (!entry.getKey().isAssignableFrom(event.getClass())) {
				continue;
			}
			for (EventListener handler : entry.getValue()) {
				try {
					handler.method().invoke(handler.owner(), event);
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException("Event handler failed: " + handler.method(), e);
				}
			}
		}
	}

	private List<EventListener> findHandlers(Object listener) {
		List<EventListener> result = new ArrayList<>();
		Class<?> clazz = listener.getClass();
		while (clazz != null && clazz != Object.class) {
			for (Method method : clazz.getDeclaredMethods()) {
				Subscribe subscribe = method.getAnnotation(Subscribe.class);
				if (subscribe == null || method.getParameterCount() != 1) {
					continue;
				}
				Class<?> paramType = method.getParameterTypes()[0];
				if (!Event.class.isAssignableFrom(paramType)) {
					continue;
				}
				method.setAccessible(true);
				result.add(new EventListener(listener, method, paramType, subscribe.priority()));
			}
			clazz = clazz.getSuperclass();
		}
		return result;
	}
}
