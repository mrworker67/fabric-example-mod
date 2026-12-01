package com.kapi.client.module.modules;

import com.kapi.client.KapiClient;
import com.kapi.client.module.KapiModule;
import com.kapi.client.module.Modules;
import com.kapi.client.module.setting.NumberSetting;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ZoomModule extends KapiModule {
	public final NumberSetting zoomAmount = this.register(new NumberSetting("amount", "Zoom amount", 4.0, 1.5, 10.0, 0.5));

	private static float currentZoom = 1.0F;

	public ZoomModule() {
		super("zoom", "Zoom", "Hold the zoom key for a closer look.");
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		float target = 1.0F;

		if (Modules.ZOOM.isEnabled() && minecraft.screen == null && minecraft.player != null) {
			KeyMapping key = KapiClient.getZoomKey();
			if (key != null && key.isDown()) {
				target = Modules.ZOOM.zoomAmount.value().floatValue();
			}
		}

		currentZoom += (target - currentZoom) * 0.4F;
		if (Math.abs(target - currentZoom) < 0.02F) {
			currentZoom = target;
		}
	}

	public static float fovMultiplier() {
		return currentZoom <= 1.0F ? 1.0F : 1.0F / currentZoom;
	}
}
