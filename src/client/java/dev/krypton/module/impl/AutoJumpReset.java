package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Jump Reset - Automatically jumps when taking knockback
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=10).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoJumpReset extends Module {
	// No settings in the original jar.

	public AutoJumpReset() {
		super("Auto Jump Reset", "Automatically jumps when taking knockback", ModuleCategory.COMBAT, 10L);
	}

}
