package com.kapy.client.module.setting;

import com.google.gson.JsonElement;

public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final T defaultValue;
	private T value;

	protected Setting(String id, String name, T defaultValue) {
		this.id = id;
		this.name = name;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String id() {
		return this.id;
	}

	public String name() {
		return this.name;
	}

	public T value() {
		return this.value;
	}

	public void set(T value) {
		this.value = value;
	}

	public T defaultValue() {
		return this.defaultValue;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
