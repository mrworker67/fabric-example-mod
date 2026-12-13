package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Anchor Optimizer - Makes exploded anchors disappear instantly client-side so you can place the next one faster
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AnchorOptimizer extends Module {
	// No settings in the original jar.

	public AnchorOptimizer() {
		super("Anchor Optimizer", "Makes exploded anchors disappear instantly client-side so you can place the next one faster", ModuleCategory.COMBAT, 0L);
	}

}
