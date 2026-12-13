package dev.krypton.module.impl;

import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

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
