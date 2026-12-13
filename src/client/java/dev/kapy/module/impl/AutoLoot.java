package dev.kapy.module.impl;

import dev.kapy.setting.KeybindSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Auto Loot - Automatically Loots for you
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoLoot extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final NumberSetting minimumTotems = new NumberSetting("Minimum Totems", 1, 0, 64, 1);
	private final NumberSetting minimumPearls = new NumberSetting("Minimum Pearls", 1, 0, 64, 1);

	public AutoLoot() {
		super("Auto Loot", "Automatically Loots for you", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(minimumTotems);
		addSetting(minimumPearls);
	}

}
