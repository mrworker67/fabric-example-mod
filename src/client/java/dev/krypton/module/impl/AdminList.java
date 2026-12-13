package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.setting.StringListSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Admin List - Shows online admins with skin heads. Uses the main HUD opacity.
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AdminList extends Module {
	private final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFFFFFFFF);
	private final StringListSetting admins = new StringListSetting("Admins", java.util.List.of());
	private final BooleanSetting showOffline = new BooleanSetting("Show Offline", false);
	private final PositionSetting position = new PositionSetting("Position", 10, 10);

	public AdminList() {
		super("Admin List", "Shows online admins with skin heads. Uses the main HUD opacity.", ModuleCategory.DONUT, 0L);
	}
	@Override
	public void init() {
		addSetting(accentColor);
		addSetting(admins);
		addSetting(showOffline);
		addSetting(position);
	}

}
