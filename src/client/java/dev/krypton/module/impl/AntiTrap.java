package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Anti Trap - Module that helps you escape Polish traps
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AntiTrap extends Module {
	// No settings in the original jar.

	public AntiTrap() {
		super("Anti Trap", "Module that helps you escape Polish traps", ModuleCategory.DONUT, 0L);
	}

}
