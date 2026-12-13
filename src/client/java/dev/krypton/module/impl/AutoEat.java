package dev.krypton.module.impl;

import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Eat - It detects whenever the hungerbar/health falls a certain threshold, selects food in your hotbar, and starts eating.
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoEat extends Module {
	private final NumberSetting healthThreshold = new NumberSetting("Health Threshold", 1, 0, 10, 1);
	private final NumberSetting hungerThreshold = new NumberSetting("Hunger Threshold", 1, 0, 10, 1);

	public AutoEat() {
		super("Auto Eat", "It detects whenever the hungerbar/health falls a certain threshold, selects food in your hotbar, and starts eating.", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(healthThreshold);
		addSetting(hungerThreshold);
	}

}
