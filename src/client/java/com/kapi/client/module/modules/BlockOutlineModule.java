package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.ColorSetting;
import com.kapi.client.module.setting.NumberSetting;

public class BlockOutlineModule extends KapiModule {
	public final ColorSetting outlineColor = this.register(new ColorSetting("color", "Outline colour", 0xFFFFFFFF));
	public final NumberSetting width = this.register(new NumberSetting("width", "Outline width", 2.0, 1.0, 6.0, 0.5));

	public BlockOutlineModule() {
		super("block_outline", "Block Outline", "Changes the colour and width of the block outline.");
	}
}
