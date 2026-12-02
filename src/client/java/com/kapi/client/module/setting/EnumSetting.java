package com.kapi.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] values;

	public EnumSetting(String id, String name, E defaultValue) {
		super(id, name, defaultValue);
		this.values = defaultValue.getDeclaringClass().getEnumConstants();
	}

	public E[] values() {
		return this.values.clone();
	}

	public void cycle() {
		int index = 0;
		for (int i = 0; i < this.values.length; i++) {
			if (this.values[i] == this.value()) {
				index = i;
				break;
			}
		}
		this.set(this.values[(index + 1) % this.values.length]);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value().name());
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive()) {
			return;
		}
		String name = json.getAsString();
		for (E value : this.values) {
			if (value.name().equalsIgnoreCase(name)) {
				this.set(value);
				return;
			}
		}
	}
}
