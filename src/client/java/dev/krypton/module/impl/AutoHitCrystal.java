package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Hit Crystal - Automatically hit-crystals for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoHitCrystal extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final BooleanSetting checkPlace = new BooleanSetting("Check Place", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final NumberSetting placeDelay = new NumberSetting("Place Delay", 200, 0, 1000, 10);
	private final BooleanSetting workWithTotem = new BooleanSetting("Work With Totem", false);
	private final BooleanSetting workWithCrystal = new BooleanSetting("Work With Crystal", false);
	private final BooleanSetting swordSwap = new BooleanSetting("Sword Swap", false);

	public AutoHitCrystal() {
		super("Auto Hit Crystal", "Automatically hit-crystals for you", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(checkPlace);
		addSetting(switchDelay);
		addSetting(placeDelay);
		addSetting(workWithTotem);
		addSetting(workWithCrystal);
		addSetting(swordSwap);
	}

}
