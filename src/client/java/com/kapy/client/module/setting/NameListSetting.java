package com.kapy.client.module.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * An unlimited list of player names. Names are added one at a time from the
 * interface and can be removed again by clicking their chip.
 */
public class NameListSetting extends Setting<List<String>> {
	public static final int MAX_NAME_LENGTH = 16;

	private final int limit;

	public NameListSetting(String id, String name, int limit) {
		super(id, name, List.of());
		this.limit = Math.max(1, limit);
	}

	public List<String> names() {
		return this.value();
	}

	public int limit() {
		return this.limit;
	}

	public boolean isEmpty() {
		return this.value().isEmpty();
	}

	/**
	 * Adds one name, ignoring blanks, duplicates and names past the limit.
	 */
	public boolean add(String raw) {
		String clean = sanitize(raw);
		if (clean.isEmpty() || this.value().size() >= this.limit) {
			return false;
		}

		for (String existing : this.value()) {
			if (existing.equalsIgnoreCase(clean)) {
				return false;
			}
		}

		List<String> next = new ArrayList<>(this.value());
		next.add(clean);
		super.set(Collections.unmodifiableList(next));
		return true;
	}

	public boolean remove(String raw) {
		String clean = sanitize(raw);
		if (clean.isEmpty()) {
			return false;
		}

		List<String> next = new ArrayList<>(this.value());
		if (!next.removeIf(entry -> entry.equalsIgnoreCase(clean))) {
			return false;
		}

		super.set(Collections.unmodifiableList(next));
		return true;
	}

	/**
	 * A random face from the list, used to vary the guardian alert.
	 */
	public String random() {
		List<String> names = this.value();
		if (names.isEmpty()) {
			return "";
		}
		return names.get(ThreadLocalRandom.current().nextInt(names.size()));
	}

	@Override
	public void set(List<String> value) {
		List<String> next = new ArrayList<>();
		if (value != null) {
			for (String entry : value) {
				String clean = sanitize(entry);
				if (clean.isEmpty() || next.size() >= this.limit) {
					continue;
				}
				boolean duplicate = false;
				for (String existing : next) {
					if (existing.equalsIgnoreCase(clean)) {
						duplicate = true;
						break;
					}
				}
				if (!duplicate) {
					next.add(clean);
				}
			}
		}
		super.set(Collections.unmodifiableList(next));
	}

	public static String sanitize(String raw) {
		if (raw == null) {
			return "";
		}

		String trimmed = raw.trim();
		StringBuilder out = new StringBuilder(Math.min(MAX_NAME_LENGTH, trimmed.length()));
		for (int i = 0; i < trimmed.length() && out.length() < MAX_NAME_LENGTH; i++) {
			char character = trimmed.charAt(i);
			if ((character >= 'a' && character <= 'z')
					|| (character >= 'A' && character <= 'Z')
					|| (character >= '0' && character <= '9')
					|| character == '_') {
				out.append(character);
			}
		}
		return out.toString();
	}

	@Override
	public JsonElement toJson() {
		JsonArray array = new JsonArray();
		for (String name : this.value()) {
			array.add(name);
		}
		return array;
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null) {
			return;
		}

		if (json.isJsonArray()) {
			List<String> names = new ArrayList<>();
			for (JsonElement element : json.getAsJsonArray()) {
				if (element != null && element.isJsonPrimitive()) {
					names.add(element.getAsString());
				}
			}
			this.set(names);
		} else if (json.isJsonPrimitive()) {
			// Older configs stored a single face name as a plain string.
			this.set(List.of(json.getAsString()));
		}
	}
}
