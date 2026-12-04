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
}
