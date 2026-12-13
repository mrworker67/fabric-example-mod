package dev.kapy.module.impl;

import dev.kapy.module.impl.mode.TeleportRequestType;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.NumberRangeSetting;
import dev.kapy.setting.StringSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Auto Tpa - Module that helps you teleport streamers to you
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoTpa extends Module {
	private final NumberRangeSetting delay = new NumberRangeSetting("Delay", 0, 10, 0, 100, 1);
	private final EnumSetting<TeleportRequestType> mode = new EnumSetting<>("Mode", TeleportRequestType.Tpa, TeleportRequestType.class);
	private final StringSetting player = new StringSetting("Player", "");

	public AutoTpa() {
		super("Auto Tpa", "Module that helps you teleport streamers to you", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(delay);
		addSetting(mode);
		addSetting(player);
	}

}
