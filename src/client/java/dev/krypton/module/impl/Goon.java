package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Goon - 
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class Goon extends Module {
	private final BooleanSetting hauntBeingATard = new BooleanSetting("Haunt Being A Tard", false);

	public Goon() {
		super("Goon", "", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(hauntBeingATard);
	}

}
