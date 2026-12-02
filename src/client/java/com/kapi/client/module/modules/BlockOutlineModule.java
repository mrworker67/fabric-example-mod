package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.BooleanSetting;
import com.kapi.client.module.setting.ColorSetting;
import com.kapi.client.module.setting.NumberSetting;

public class BlockOutlineModule extends KapiModule {
	public final ColorSetting outlineColor = this.register(new ColorSetting("color", "Outline colour", 0xFFFFFFFF));
	public final NumberSetting width = this.register(new NumberSetting("width", "Outline width", 2.0, 1.0, 6.0, 0.5));
	public final NumberSetting opacity = this.register(new NumberSetting("opacity", "Outline opacity", 100.0, 10.0, 100.0, 5.0));
	public final BooleanSetting pulse = this.register(new BooleanSetting("pulse", "Pulse", false));

	private float visibleWidth = 0.0F;
	private float visibleOpacity = 0.0F;

	public BlockOutlineModule() {
		super("block_outline", "Block Outline", "Changes the block outline colour, width and opacity.");
	}

	@Override
	public void tick() {
		float widthTarget = this.isEnabled() ? this.width.value().floatValue() : 0.0F;
		float opacityTarget = this.isEnabled() ? this.opacity.value().floatValue() / 100.0F : 0.0F;

		this.visibleWidth += (widthTarget - this.visibleWidth) * 0.22F;
		this.visibleOpacity += (opacityTarget - this.visibleOpacity) * 0.22F;
		if (Math.abs(widthTarget - this.visibleWidth) < 0.01F) {
			this.visibleWidth = widthTarget;
		}
		if (Math.abs(opacityTarget - this.visibleOpacity) < 0.005F) {
			this.visibleOpacity = opacityTarget;
		}
	}

	public float visibleWidth() {
		return this.visibleWidth;
	}

	/**
	 * Outline colour with the smoothed opacity, optionally breathing with a gentle sine pulse.
	 */
	public int renderColor() {
		double opacity = this.visibleOpacity;
		if (this.pulse.value()) {
			double time = System.nanoTime() / 1_000_000_000.0;
			opacity *= 0.72 + 0.28 * Math.sin(time * 3.9);
		}
		int alpha = Math.max(0, Math.min(255, (int) Math.round(opacity * 255.0)));
		int color = this.outlineColor.value();
		return (alpha << 24) | (color & 0xFFFFFF);
	}
}
