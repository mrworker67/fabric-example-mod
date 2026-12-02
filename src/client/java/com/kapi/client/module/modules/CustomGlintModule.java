package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.BooleanSetting;
import com.kapi.client.module.setting.ColorSetting;
import com.kapi.client.module.setting.NumberSetting;

public class CustomGlintModule extends KapiModule {
	public final ColorSetting glintColor = this.register(new ColorSetting("color", "Glint colour", 0xFFB388FF));
	public final NumberSetting intensity = this.register(new NumberSetting("intensity", "Glint brightness", 100.0, 20.0, 100.0, 5.0));
	public final BooleanSetting rainbow = this.register(new BooleanSetting("rainbow", "Rainbow glint", false));
	public final NumberSetting speed = this.register(new NumberSetting("speed", "Rainbow speed", 0.6, 0.1, 3.0, 0.05));

	private float visibleIntensity = this.intensity.value().floatValue() / 100.0F;

	public CustomGlintModule() {
		super("custom_glint", "Custom Glint", "Recolours the enchantment glint, with an optional rainbow cycle.");
	}

	@Override
	public void tick() {
		float target = this.intensity.value().floatValue() / 100.0F;
		this.visibleIntensity += (target - this.visibleIntensity) * 0.25F;
		if (Math.abs(target - this.visibleIntensity) < 0.01F) {
			this.visibleIntensity = target;
		}
	}

	/**
	 * Current tint as an RGB int; rainbow mode advances with real time so it stays smooth between ticks.
	 */
	public int renderColor() {
		if (this.rainbow.value()) {
			double time = System.nanoTime() / 1_000_000_000.0;
			double angle = time * this.speed.value() * 1.7;
			int red = wave(angle);
			int green = wave(angle + 2.0943951023931953);
			int blue = wave(angle + 4.1887902047863905);
			return (shade(red) << 16) | (shade(green) << 8) | shade(blue);
		}

		int color = this.glintColor.value();
		int red = shade(((color >>> 16) & 0xFF) / 255.0F);
		int green = shade(((color >>> 8) & 0xFF) / 255.0F);
		int blue = shade((color & 0xFF) / 255.0F);
		return (red << 16) | (green << 8) | blue;
	}

	private static int wave(double angle) {
		return (int) Math.round(127.5 + 127.5 * Math.sin(angle));
	}

	private int shade(float channel) {
		return Math.max(0, Math.min(255, Math.round(channel * this.visibleIntensity * 255.0F)));
	}
}
