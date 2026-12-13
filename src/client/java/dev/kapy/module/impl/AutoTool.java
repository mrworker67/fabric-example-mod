package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Auto Tool - Module that automatically switches to best tool
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoTool extends Module {
	private final BooleanSetting antiBreak = new BooleanSetting("Anti Break", false);
	private final NumberSetting antiBreakPercentage = new NumberSetting("Anti Break Percentage", 50, 0, 100, 5);

	public AutoTool() {
		super("Auto Tool", "Module that automatically switches to best tool", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(antiBreak);
		addSetting(antiBreakPercentage);
	}

}
