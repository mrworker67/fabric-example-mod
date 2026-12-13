package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberRangeSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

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
