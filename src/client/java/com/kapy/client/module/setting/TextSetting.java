package com.kapy.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/**
 * A short free-text setting, used for player names.
 */
public class TextSetting extends Setting<String> {
	private final int maxLength;

	public TextSetting(String id, String name, String defaultValue, int maxLength) {
		super(id, name, defaultValue == null ? "" : defaultValue);
		this.maxLength = Math.max(1, maxLength);
	}

	@Override
	public void set(String value) {
		String next = value == null ? "" : value.trim();
		if (next.length() > this.maxLength) {
			next = next.substring(0, this.maxLength);
		}
		super.set(next);
	}

	public int maxLength() {
		return this.maxLength;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value());
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive()) {
			this.set(json.getAsString());
		}
	}
}
