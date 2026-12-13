package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.setting.StorageColorMapSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Storage ESP - Renders storage blocks through walls
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class StorageESP extends Module {
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final BooleanSetting tracers = new BooleanSetting("Tracers", false);
	private final NumberSetting renderDistance = new NumberSetting("Render Distance", 4, 0, 64, 1);
	private final StorageColorMapSetting colors = new StorageColorMapSetting("Colors");

	public StorageESP() {
		super("Storage ESP", "Renders storage blocks through walls", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(alpha);
		addSetting(tracers);
		addSetting(renderDistance);
		addSetting(colors);
	}

}
