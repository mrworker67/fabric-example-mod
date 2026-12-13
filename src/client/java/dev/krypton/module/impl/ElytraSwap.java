package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Elytra Swap - Seamlessly swap between an Elytra and a Chestplate with a configurable keybinding
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class ElytraSwap extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final BooleanSetting moveToSlot = new BooleanSetting("Move To Slot", false);
	private final NumberSetting elytraSlot = new NumberSetting("Elytra Slot", 0, 0, 8, 1);

	public ElytraSwap() {
		super("Elytra Swap", "Seamlessly swap between an Elytra and a Chestplate with a configurable keybinding", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(delay);
		addSetting(switchBack);
		addSetting(switchDelay);
		addSetting(moveToSlot);
		addSetting(elytraSlot);
	}

}
