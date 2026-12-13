package dev.krypton.module.impl;

import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Weather Notifier - Notifies you when the weather changes
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class WeatherNotifier extends Module {
	private final ColorPaletteSetting clearColor = new ColorPaletteSetting("Clear Color", 0xFFFFFFFF);
	private final ColorPaletteSetting rainColor = new ColorPaletteSetting("Rain Color", 0xFFFFFFFF);
	private final ColorPaletteSetting thunderColor = new ColorPaletteSetting("Thunder Color", 0xFFFFFFFF);
	private final PositionSetting position = new PositionSetting("Position", 10, 10);

	public WeatherNotifier() {
		super("Weather Notifier", "Notifies you when the weather changes", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(clearColor);
		addSetting(rainColor);
		addSetting(thunderColor);
		addSetting(position);
	}

}
