package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.MobColorMapSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Mob ESP - Highlights mobs through walls
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class MobESP extends Module {
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final BooleanSetting tracers = new BooleanSetting("Tracers", false);
	private final MobColorMapSetting colors = new MobColorMapSetting("Colors");

	public MobESP() {
		super("Mob ESP", "Highlights mobs through walls", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(alpha);
		addSetting(tracers);
		addSetting(colors);
	}

}
