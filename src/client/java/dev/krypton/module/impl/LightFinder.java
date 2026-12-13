package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Light Finder - Renders all light sections for base finding
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=64).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class LightFinder extends Module {
	private final ColorPaletteSetting color = new ColorPaletteSetting("Color", 0xFFFFFFFF);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final NumberSetting renderDistance = new NumberSetting("Render Distance", 4, 0, 64, 1);
	private final BooleanSetting shadeByLevel = new BooleanSetting("Shade By Level", false);

	public LightFinder() {
		super("Light Finder", "Renders all light sections for base finding", ModuleCategory.BASEFINDING, 64L);
	}
	@Override
	public void init() {
		addSetting(color);
		addSetting(alpha);
		addSetting(renderDistance);
		addSetting(shadeByLevel);
	}

}
