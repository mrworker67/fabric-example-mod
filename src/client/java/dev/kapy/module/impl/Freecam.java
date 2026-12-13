package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Freecam - Lets you move freely around the world without actually moving
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class Freecam extends Module {
	private final NumberSetting speed = new NumberSetting("Speed", 1, 0, 10, 0.1);
	private final BooleanSetting continueWalking = new BooleanSetting("Continue Walking", false);

	public Freecam() {
		super("Freecam", "Lets you move freely around the world without actually moving", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(speed);
		addSetting(continueWalking);
	}

}
