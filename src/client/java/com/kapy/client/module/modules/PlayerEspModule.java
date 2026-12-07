package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.NumberSetting;

public class PlayerEspModule extends KapyModule {
	public final ColorSetting color = this.register(new ColorSetting("color", "Outline colour", 0xFFFF5C5C));
	public final NumberSetting thickness = this.register(new NumberSetting("thickness", "Outline thickness", 2.0, 1.0, 6.0, 0.5));
	public final BooleanSetting tracers = this.register(new BooleanSetting("tracers", "Tracers", true));
	public final NumberSetting tracerThickness = this.register(new NumberSetting("tracer_thickness", "Tracer thickness", 2.0, 1.0, 6.0, 0.5));
	public final BooleanSetting throughWalls = this.register(new BooleanSetting("through_walls", "Through walls", true));
	public final BooleanSetting glow = this.register(new BooleanSetting("glow", "Glow", true));
	public final NumberSetting fillAlpha = this.register(new NumberSetting("fill_alpha", "Fill alpha", 22.0, 0.0, 100.0, 1.0));
	public final NumberSetting maxDistance = this.register(new NumberSetting("max_distance", "Max distance", 160.0, 16.0, 256.0, 8.0));
	public final NumberSetting fadeSpeed = this.register(new NumberSetting("fade_speed", "Fade speed", 1.0, 0.25, 3.0, 0.25));

	public PlayerEspModule() {
		super(KapyCategory.DONUTSMP, "player_esp", "Player ESP",
				"Outlines other players through walls.");
	}

	public int color() {
		return this.color.value();
	}

	public float thickness() {
		return this.thickness.value().floatValue();
	}

	public boolean tracers() {
		return this.tracers.value();
	}

	public float tracerThickness() {
		return this.tracerThickness.value().floatValue();
	}

	public boolean throughWalls() {
		return this.throughWalls.value();
	}

	public boolean glow() {
		return this.glow.value();
	}

	public float fillAlpha() {
		return this.fillAlpha.value().floatValue() / 100.0F;
	}

	public double maxDistance() {
		return this.maxDistance.value();
	}

	public float fadeSpeed() {
		return this.fadeSpeed.value().floatValue();
	}
}
