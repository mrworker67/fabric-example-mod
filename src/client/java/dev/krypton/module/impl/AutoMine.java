package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Mine - Module that allows players to automatically mine
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoMine extends Module {
	private final BooleanSetting lockView = new BooleanSetting("Lock View", false);
	private final NumberSetting pitch = new NumberSetting("Pitch", 1, 0, 10, 1);
	private final NumberSetting yaw = new NumberSetting("Yaw", 1, 0, 10, 1);

	public AutoMine() {
		super("Auto Mine", "Module that allows players to automatically mine", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(lockView);
		addSetting(pitch);
		addSetting(yaw);
	}

}
