package com.kapy.client.module.modules;

import com.kapy.client.KapyClient;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.Modules;
import com.kapy.client.module.setting.NumberSetting;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ZoomModule extends KapyModule {
	public final NumberSetting zoomAmount = this.register(new NumberSetting("amount", "Zoom amount", 4.0, 1.5, 10.0, 0.5));
	public final NumberSetting smoothness = this.register(new NumberSetting("smoothness", "Smoothness", 0.55, 0.1, 1.0, 0.05));

	private static float currentZoom = 1.0F;
	private static float targetZoom = 1.0F;
	private static long lastFrame = 0L;

	public ZoomModule() {
		super("zoom", "Zoom", "Hold the zoom key for a smooth, adjustable zoom.");
	}

	@Override
	public void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		float target = 1.0F;

		if (this.isEnabled() && minecraft.screen == null && minecraft.player != null) {
			KeyMapping key = KapyClient.getZoomKey();
			if (key != null && key.isDown()) {
				target = this.zoomAmount.value().floatValue();
			}
		}

		targetZoom = target;
	}

	/**
	 * Frame-rate independent easing so zooming feels smooth at any FPS.
	 */
	public static float fovMultiplier() {
		long now = System.nanoTime();
		float delta = lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - lastFrame) / 1_000_000_000.0F);
		lastFrame = now;

		if (Math.abs(targetZoom - currentZoom) > 0.001F) {
			float speed = 8.0F + Modules.ZOOM.smoothness.value().floatValue() * 26.0F;
			float factor = 1.0F - (float) Math.exp(-delta * speed);
			currentZoom += (targetZoom - currentZoom) * factor;
			if (Math.abs(targetZoom - currentZoom) < 0.005F) {
				currentZoom = targetZoom;
			}
		}

		return currentZoom <= 1.0F ? 1.0F : 1.0F / currentZoom;
	}
}
