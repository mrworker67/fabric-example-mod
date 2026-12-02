package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.EnumSetting;
import com.kapi.client.module.setting.NumberSetting;

public class CustomSkyModule extends KapiModule {
	public final EnumSetting<SkyTheme> theme = this.register(new EnumSetting<>("theme", "Sky theme", SkyTheme.AURORA));
	public final NumberSetting intensity = this.register(new NumberSetting("intensity", "Aurora intensity", 100.0, 20.0, 100.0, 5.0));

	public CustomSkyModule() {
		super("custom_sky", "Custom Sky", "Turns the sky into a living aurora night, without touching the fog.");
	}

	public boolean auroraActive() {
		return this.isEnabled() && this.theme.value() == SkyTheme.AURORA;
	}

	public float auroraIntensity() {
		return this.intensity.value().floatValue() / 100.0F;
	}

	/**
	 * Deep polar-night blue that drifts slowly toward teal.
	 */
	public int skyColor() {
		double time = System.nanoTime() / 1_000_000_000.0;
		float drift = (float) (0.5 + 0.5 * Math.sin(time * 0.09));
		return blend(0xFF050A18, 0xFF0A202A, drift);
	}

	/**
	 * Aurora glow used for the existing sunrise/sunset band, when the game shows one.
	 */
	public int horizonColor() {
		double time = System.nanoTime() / 1_000_000_000.0;
		float drift = (float) (0.5 + 0.5 * Math.sin(time * 0.13 + 1.7));
		return blend(0xFF1D7A60, 0xFF432C87, drift);
	}

	private static int blend(int from, int to, float amount) {
		int red = Math.round(((from >>> 16) & 0xFF) + ((((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * amount));
		int green = Math.round(((from >>> 8) & 0xFF) + ((((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * amount));
		int blue = Math.round((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * amount));
		return 0xFF000000 | (red << 16) | (green << 8) | blue;
	}
}
