package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Name Protect - Replaces your name with given one.
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class NameProtect extends Module {
	private final StringSetting fakeName = new StringSetting("Fake Name", "");
	private final BooleanSetting hideOthersNames = new BooleanSetting("Hide Others Names", false);

	public NameProtect() {
		super("Name Protect", "Replaces your name with given one.", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(fakeName);
		addSetting(hideOthersNames);
	}

}
