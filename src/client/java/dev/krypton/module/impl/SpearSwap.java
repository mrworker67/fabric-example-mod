package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Spear Swap - Switches to a spear when attacking.
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SpearSwap extends Module {
	private final BooleanSetting lunge = new BooleanSetting("Lunge", false);
	private final BooleanSetting sharpness = new BooleanSetting("Sharpness", false);
	private final BooleanSetting onlySword = new BooleanSetting("Only Sword", false);
	private final BooleanSetting onlyAxe = new BooleanSetting("Only Axe", false);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);

	public SpearSwap() {
		super("Spear Swap", "Switches to a spear when attacking.", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(lunge);
		addSetting(sharpness);
		addSetting(onlySword);
		addSetting(onlyAxe);
		addSetting(switchBack);
		addSetting(switchDelay);
	}

}
