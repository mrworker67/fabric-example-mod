package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.NumberSetting;

public class FullbrightModule extends KapiModule {
	public final NumberSetting brightness = this.register(new NumberSetting("brightness", "Brightness", 100.0, 20.0, 100.0, 5.0));

	private float visibleBrightness = 0.0F;

	public FullbrightModule() {
		super("fullbright", "Fullbright", "Raises the light map, fading smoothly in and out.");
	}

	@Override
	public void tick() {
		float target = this.isEnabled() ? this.brightness.value().floatValue() / 100.0F : 0.0F;
		this.visibleBrightness += (target - this.visibleBrightness) * 0.16F;
		if (Math.abs(target - this.visibleBrightness) < 0.005F) {
			this.visibleBrightness = target;
		}
	}

	public float visibleBrightness() {
		return this.visibleBrightness;
	}
}
