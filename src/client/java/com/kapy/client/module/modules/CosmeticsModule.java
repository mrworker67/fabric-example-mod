package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NumberSetting;

public class CosmeticsModule extends KapyModule {
	public final EnumSetting<CosmeticsStyle> style = this.register(new EnumSetting<>("style", "Style", CosmeticsStyle.AURA));
	public final ColorSetting color = this.register(new ColorSetting("color", "Colour", 0xFF7CF7FF));
	public final NumberSetting size = this.register(new NumberSetting("size", "Size", 1.0, 0.7, 1.4, 0.05));
	public final NumberSetting brightness = this.register(new NumberSetting("brightness", "Brightness", 85.0, 20.0, 100.0, 5.0));
	public final BooleanSetting animated = this.register(new BooleanSetting("animated", "Animated", true));
	public final BooleanSetting otherPlayers = this.register(new BooleanSetting("other_players", "Other players", false));
	// Deliberately last: one switch to hide every cosmetic without turning the
	// module off.
	public final BooleanSetting visible = this.register(new BooleanSetting("visible", "Show cosmetics", true));

	public CosmeticsModule() {
		// The config id stays "cosmetic" so an existing setup keeps its saved
		// style, colour, size and switches after the display-name change.
		super(KapyCategory.VISUALS, "cosmetic", "Cosmetics",
				"Choose an aura, halo, wings, crown or orbit. Best seen in third person or with Freelook.");
	}

	/**
	 * True only when the module and the final visibility switch are both on.
	 */
	public boolean visible() {
		return this.isEnabled() && this.visible.value();
	}

	public CosmeticsStyle style() {
		return this.style.value();
	}

	public boolean otherPlayers() {
		return this.otherPlayers.value();
	}

	public boolean animated() {
		return this.animated.value();
	}

	public float size() {
		return this.size.value().floatValue();
	}

	/**
	 * A 0..1 opacity multiplier shared by every layer.
	 */
	public float brightness() {
		return this.brightness.value().floatValue() / 100.0F;
	}

	public int color() {
		return 0xFF000000 | (this.color.value() & 0xFFFFFF);
	}
}
