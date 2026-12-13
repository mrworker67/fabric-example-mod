package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Elytra Glide - Starts flying when attempting to use a firework
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class ElytraGlide extends Module {
	// No settings in the original jar.

	public ElytraGlide() {
		super("Elytra Glide", "Starts flying when attempting to use a firework", ModuleCategory.MISC, 0L);
	}

}
