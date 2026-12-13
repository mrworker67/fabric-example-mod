package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.HorizontalSide;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Clicker - Automatically clicks for you
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoClicker extends Module {
	private final BooleanSetting onClick = new BooleanSetting("On Click", false);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final NumberSetting chance = new NumberSetting("Chance", 50, 0, 100, 5);
	private final EnumSetting<HorizontalSide> actions = new EnumSetting<>("Actions", HorizontalSide.Left, HorizontalSide.class);

	public AutoClicker() {
		super("Auto Clicker", "Automatically clicks for you", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(onClick);
		addSetting(delay);
		addSetting(chance);
		addSetting(actions);
	}

}
