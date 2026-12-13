package dev.krypton.module.impl;

import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Netherite Finder - Finds netherites
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=320).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class NetheriteFinder extends Module {
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final NumberSetting range = new NumberSetting("Range", 4, 0, 64, 1);

	public NetheriteFinder() {
		super("Netherite Finder", "Finds netherites", ModuleCategory.DONUT, 320L);
	}
	@Override
	public void init() {
		addSetting(alpha);
		addSetting(range);
	}

}
