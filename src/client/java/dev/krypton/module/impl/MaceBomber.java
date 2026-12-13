package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.MaceBomberTargetMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Mace Bomber - Dive bomb targets with mace using elytra
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=250).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class MaceBomber extends Module {
	private final EnumSetting<MaceBomberTargetMode> targetPriority = new EnumSetting<>("Target Priority", MaceBomberTargetMode.Nearest, MaceBomberTargetMode.class);
	private final StringSetting targetName = new StringSetting("Target Name", "");
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);

	public MaceBomber() {
		super("Mace Bomber", "Dive bomb targets with mace using elytra", ModuleCategory.COMBAT, 250L);
	}
	@Override
	public void init() {
		addSetting(targetPriority);
		addSetting(targetName);
		addSetting(ignoreFriends);
	}

}
