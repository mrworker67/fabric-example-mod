package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * RealHitBox - Shows Players Actual HitBox
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class RealHitBox extends Module {
	// No settings in the original jar.

	public RealHitBox() {
		super("RealHitBox", "Shows Players Actual HitBox", ModuleCategory.RENDER, 0L);
	}

}
