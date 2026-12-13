package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.MovementDirection;
import dev.krypton.setting.EnumSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Walk - Automatically walks in a chosen direction
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoWalk extends Module {
	private final EnumSetting<MovementDirection> direction = new EnumSetting<>("Direction", MovementDirection.Forward, MovementDirection.class);

	public AutoWalk() {
		super("Auto Walk", "Automatically walks in a chosen direction", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(direction);
	}

}
