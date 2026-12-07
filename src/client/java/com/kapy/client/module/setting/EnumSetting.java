package com.kapy.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.function.Function;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] values;
	private final Function<E, String> labeler;

	public EnumSetting(String id, String name, E defaultValue) {
		this(id, name, defaultValue, null);
	}

	/**
	 * Same setting, with an optional display label for values whose Java name
	 * cannot express the label, such as {@code ANBS+ Scan}.
	 */
	public EnumSetting(String id, String name, E defaultValue, Function<E, String> labeler) {
		super(id, name, defaultValue);
		this.values = defaultValue.getDeclaringClass().getEnumConstants();
		this.labeler = labeler;
	}

	/**
	 * @return the custom label, or {@code null} when the GUI should humanise the
	 * enum constant's name itself.
	 */
	public String label(E value) {
		return this.labeler == null ? null : this.labeler.apply(value);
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
