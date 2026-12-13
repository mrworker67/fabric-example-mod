package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Anti Vanish Alert - Local hint when a previously visible player remains in tab but disappears for 5 seconds; not proof of staff vanish.
 * Category: VISUAL (modules.json categoryOrdinal=6, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AntiVanishAlert extends Module {
	// No settings in the original jar.

	public AntiVanishAlert() {
		super("Anti Vanish Alert", "Local hint when a previously visible player remains in tab but disappears for 5 seconds; not proof of staff vanish.", ModuleCategory.VISUAL, 0L);
	}

}
