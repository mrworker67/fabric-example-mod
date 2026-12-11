package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NumberSetting;

public class CosmeticsModule extends KapyModule {
	public final EnumSetting<CosmeticsStyle> style = this.register(new EnumSetting<>("style", "Style", CosmeticsStyle.AURA));

	// One look selector per cosmetic type. Only the selector matching the
	// active style is visible, so the panel stays short while every type keeps
	// its own remembered look.
	public final EnumSetting<AuraStyle> auraStyle = this.register(new EnumSetting<>("aura_style", "Aura look", AuraStyle.CLASSIC));
	public final EnumSetting<HaloStyle> haloStyle = this.register(new EnumSetting<>("halo_style", "Halo look", HaloStyle.SERAPH));
	public final EnumSetting<WingStyle> wingStyle = this.register(new EnumSetting<>("wing_style", "Wing look", WingStyle.SERAPHIM));
	public final EnumSetting<CrownStyle> crownStyle = this.register(new EnumSetting<>("crown_style", "Crown look", CrownStyle.REGAL));
	public final EnumSetting<OrbitStyle> orbitStyle = this.register(new EnumSetting<>("orbit_style", "Orbit look", OrbitStyle.PLANETS));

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

		this.auraStyle.visibleWhen(() -> this.style.value() == CosmeticsStyle.AURA);
		this.haloStyle.visibleWhen(() -> this.style.value() == CosmeticsStyle.HALO);
		this.wingStyle.visibleWhen(() -> this.style.value() == CosmeticsStyle.WINGS);
		this.crownStyle.visibleWhen(() -> this.style.value() == CosmeticsStyle.CROWN);
		this.orbitStyle.visibleWhen(() -> this.style.value() == CosmeticsStyle.ORBIT);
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

	public AuraStyle auraStyle() {
		return this.auraStyle.value();
	}

	public HaloStyle haloStyle() {
		return this.haloStyle.value();
	}

	public WingStyle wingStyle() {
		return this.wingStyle.value();
	}

	public CrownStyle crownStyle() {
		return this.crownStyle.value();
	}

	public OrbitStyle orbitStyle() {
		return this.orbitStyle.value();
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
