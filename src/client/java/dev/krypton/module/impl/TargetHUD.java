package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Target HUD - Target health and equipment. Hides automatically 10 seconds after the last attack.
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class TargetHUD extends Module {
	private final ColorPaletteSetting healthColor = new ColorPaletteSetting("Health Color", 0xFFFFFFFF);
	private final ColorPaletteSetting nameColor = new ColorPaletteSetting("Name Color", 0xFFFFFFFF);
	private final BooleanSetting details = new BooleanSetting("Details", false);
	private final BooleanSetting armor = new BooleanSetting("Armor", false);
	private final BooleanSetting effects = new BooleanSetting("Effects", false);
	private final PositionSetting position = new PositionSetting("Position", 10, 10);

	public TargetHUD() {
		super("Target HUD", "Target health and equipment. Hides automatically 10 seconds after the last attack.", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(healthColor);
		addSetting(nameColor);
		addSetting(details);
		addSetting(armor);
		addSetting(effects);
		addSetting(position);
	}

}
