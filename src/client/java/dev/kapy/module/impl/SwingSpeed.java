package dev.kapy.module.impl;

import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * SwingSpeed - Modifies your swing animation speed (visual only)
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SwingSpeed extends Module {
	private final NumberSetting speed = new NumberSetting("Speed", 1, 0, 10, 0.1);

	public SwingSpeed() {
		super("SwingSpeed", "Modifies your swing animation speed (visual only)", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(speed);
	}

}
