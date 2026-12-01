package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.ColorSetting;

public class CustomSkyModule extends KapiModule {
	public final ColorSetting skyColor = this.register(new ColorSetting("color", "Sky colour", 0xFF78A7FF));

	public CustomSkyModule() {
		super("custom_sky", "Custom Sky", "Recolours the sky in dimensions that have one.");
	}
}
