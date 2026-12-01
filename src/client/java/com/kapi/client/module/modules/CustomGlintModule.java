package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.ColorSetting;

public class CustomGlintModule extends KapiModule {
	public final ColorSetting glintColor = this.register(new ColorSetting("color", "Glint colour", 0xFFB388FF));

	public CustomGlintModule() {
		super("custom_glint", "Custom Glint", "Recolours the enchantment glint on items and armour.");
	}
}
