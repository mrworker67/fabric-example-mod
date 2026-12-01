package com.kapi.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;

	public NumberSetting(String id, String name, double defaultValue, double min, double max, double step) {
		super(id, name, clamp(defaultValue, min, max));
		this.min = min;
		this.max = max;
		this.step = step > 0.0 ? step : 1.0;
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	@Override
	public void set(Double value) {
		double clamped = clamp(value, this.min, this.max);
		double snapped = Math.round((clamped - this.min) / this.step) * this.step + this.min;
		super.set(clamp(snapped, this.min, this.max));
	}

	public double min() {
		return this.min;
	}

	public double max() {
		return this.max;
	}

	public double step() {
		return this.step;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.value());
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive()) {
			this.set(json.getAsDouble());
		}
	}
}
