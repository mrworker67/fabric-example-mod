package com.kapy.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String id, String name, int defaultColor) {
		super(id, name, defaultColor);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value());
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive()) {
			this.set(0xFF000000 | (json.getAsInt() & 0xFFFFFF));
		}
	}
}
