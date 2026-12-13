package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.ActivationMode;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Pot - Automatically pots for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=9).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoPot extends Module {
	private final EnumSetting<ActivationMode> mode = new EnumSetting<>("Mode", ActivationMode.AUTO, ActivationMode.class);
	private final NumberSetting health = new NumberSetting("Health", 1, 0, 10, 1);
	private final NumberSetting pitch = new NumberSetting("Pitch", 1, 0, 10, 1);

	public AutoPot() {
		super("Auto Pot", "Automatically pots for you", ModuleCategory.COMBAT, 9L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(health);
		addSetting(pitch);
	}

}
