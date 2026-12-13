package dev.krypton.module.impl;


import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Spawner Beam - In singleplayer and multiplayer: beams spawners in already-loaded client chunks and reports their coordinates; never force-loads chunks.
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SpawnerBeam extends Module {
	// No settings in the original jar.

	public SpawnerBeam() {
		super("Spawner Beam", "In singleplayer and multiplayer: beams spawners in already-loaded client chunks and reports their coordinates; never force-loads chunks.", ModuleCategory.BASEFINDING, 0L);
	}

}
