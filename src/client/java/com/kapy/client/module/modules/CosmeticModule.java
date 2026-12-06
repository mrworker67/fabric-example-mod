package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NumberSetting;

public class CosmeticModule extends KapyModule {
	public final EnumSetting<CosmeticStyle> style = this.register(new EnumSetting<>("style", "Style", CosmeticStyle.AURA));
	public final ColorSetting color = this.register(new ColorSetting("color", "Colour", 0xFF7CF7FF));
	public final NumberSetting size = this.register(new NumberSetting("size", "Size", 1.0, 0.6, 1.8, 0.05));
	public final NumberSetting glow = this.register(new NumberSetting("glow", "Glow", 0.85, 0.25, 1.0, 0.05));
	public final NumberSetting speed = this.register(new NumberSetting("speed", "Animation speed", 1.0, 0.2, 2.0, 0.05));
	public final BooleanSetting pulse = this.register(new BooleanSetting("pulse", "Pulse", true));
	public final BooleanSetting rainbow = this.register(new BooleanSetting("rainbow", "Rainbow", false));
	public final BooleanSetting otherPlayers = this.register(new BooleanSetting("other_players", "Other players", false));
	// Deliberately last: a single switch to hide the visuals without turning the
	// whole module off.
	public final BooleanSetting visible = this.register(new BooleanSetting("visible", "Show cosmetics", true));

	public CosmeticModule() {
		super(KapyCategory.VISUALS, "cosmetic", "Cosmetic",
				"Adds a glowing aura, halo, wings, crown or orbit. Best seen in third person or freelook.");
	}

	/**
	 * True only when the module and the separate visibility switch are both on.
	 */
	public boolean visible() {
		return this.isEnabled() && this.visible.value();
	}

	public boolean otherPlayers() {
		return this.otherPlayers.value();
	}

	public CosmeticStyle style() {
		return this.style.value();
	}

	public float size() {
		return this.size.value().floatValue();
	}

	public float glow() {
		return this.glow.value().floatValue();
	}

	public float speed() {
		return this.speed.value().floatValue();
	}

	public boolean pulse() {
		return this.pulse.value();
	}

	/**
	 * The configured colour, optionally cycling through a pastel rainbow.
	 */
	public int color() {
		int value = this.color.value();
		if (!this.rainbow.value()) {
			return 0xFF000000 | (value & 0xFFFFFF);
		}

		double time = System.nanoTime() / 1_000_000_000.0;
		float hue = (float) ((time * 0.075 * this.speed.value()) % 1.0);
		return hsv(hue, 0.68F, 1.0F);
	}

	private static int hsv(float hue, float saturation, float value) {
		float h = ((hue % 1.0F) + 1.0F) % 1.0F * 6.0F;
		int sector = (int) Math.floor(h);
		float fraction = h - sector;
		float p = value * (1.0F - saturation);
		float q = value * (1.0F - fraction * saturation);
		float t = value * (1.0F - (1.0F - fraction) * saturation);

		float red;
		float green;
		float blue;
		switch (sector % 6) {
			case 0 -> {
				red = value;
				green = t;
				blue = p;
			}
			case 1 -> {
				red = q;
				green = value;
				blue = p;
			}
			case 2 -> {
				red = p;
				green = value;
				blue = t;
			}
			case 3 -> {
				red = p;
				green = q;
				blue = value;
			}
			case 4 -> {
				red = t;
				green = p;
				blue = value;
			}
			default -> {
				red = value;
				green = p;
				blue = q;
			}
		}

		int r = Math.round(red * 255.0F);
		int g = Math.round(green * 255.0F);
		int b = Math.round(blue * 255.0F);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
