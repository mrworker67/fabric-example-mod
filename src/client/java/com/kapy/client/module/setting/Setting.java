package com.kapy.client.module.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final T defaultValue;
	private T value;
	private BooleanSupplier visibility = () -> true;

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

	/**
	 * Declares when this control is relevant. The GUI only reads the predicate;
	 * modules never need to know how rows are laid out or hidden.
	 */
	public Setting<T> visibleWhen(BooleanSupplier condition) {
		this.visibility = condition == null ? () -> true : condition;
		return this;
	}

	public boolean isVisible() {
		return this.visibility.getAsBoolean();
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
