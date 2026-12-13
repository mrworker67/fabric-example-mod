package dev.kapy.module.impl;


import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Crystal Optimizer - Makes your crystals disappear faster client-side so you can place crystals faster
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class CrystalOptimizer extends Module {
	// No settings in the original jar.

	public CrystalOptimizer() {
		super("Crystal Optimizer", "Makes your crystals disappear faster client-side so you can place crystals faster", ModuleCategory.COMBAT, 0L);
	}

}
