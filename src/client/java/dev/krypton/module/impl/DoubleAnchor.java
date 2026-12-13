package dev.krypton.module.impl;

import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Double Anchor - Automatically Places 2 anchors
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=9).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class DoubleAnchor extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 0, 0, 8, 1);

	public DoubleAnchor() {
		super("Double Anchor", "Automatically Places 2 anchors", ModuleCategory.COMBAT, 9L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(switchDelay);
		addSetting(totemSlot);
	}

}
