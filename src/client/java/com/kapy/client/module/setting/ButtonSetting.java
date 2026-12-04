package com.kapy.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/**
 * A setting rendered as a button. It never stores a value; pressing it runs an
 * action such as previewing an alert.
 */
public class ButtonSetting extends Setting<Boolean> {
	private final Runnable action;

	public ButtonSetting(String id, String name, Runnable action) {
		super(id, name, Boolean.FALSE);
		this.action = action;
	}

	public void run() {
		this.action.run();
	}

	@Override
	public void set(Boolean value) {
		// Buttons do not hold state.
	}

	@Override
	public JsonElement toJson() {
		return JsonNull.INSTANCE;
	}

	@Override
	public void fromJson(JsonElement json) {
		// Buttons do not hold state.
	}
}
