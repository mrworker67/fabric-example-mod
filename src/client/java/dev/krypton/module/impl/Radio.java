package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.RadioStation;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Radio - Plays fire music straight from German radio stations
 * Category: CLIENT (modules.json categoryOrdinal=5, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class Radio extends Module {
	private final NumberSetting volume = new NumberSetting("Volume", 1, 0, 10, 1);
	private final EnumSetting<RadioStation> station = new EnumSetting<>("Station", RadioStation.CMRadio, RadioStation.class);

	public Radio() {
		super("Radio", "Plays fire music straight from German radio stations", ModuleCategory.CLIENT, 0L);
	}
	@Override
	public void init() {
		addSetting(volume);
		addSetting(station);
	}

}
