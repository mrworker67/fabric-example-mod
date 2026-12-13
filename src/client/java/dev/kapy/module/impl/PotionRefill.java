package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberRangeSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Potion Refill - Refills your hotbar with splash potions
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class PotionRefill extends Module {
	private final BooleanSetting healthPotOnly = new BooleanSetting("Health Pot Only", false);
	private final NumberRangeSetting delay = new NumberRangeSetting("Delay", 0, 10, 0, 100, 1);

	public PotionRefill() {
		super("Potion Refill", "Refills your hotbar with splash potions", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(healthPotOnly);
		addSetting(delay);
	}

}
