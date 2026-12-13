package dev.krypton.module.impl;

import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Seed Chunk Finder - Finds suspicious chunks using configurable server seed
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=7).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SeedChunkFinder extends Module {
	private final StringSetting serverSeed = new StringSetting("Server Seed", "");

	public SeedChunkFinder() {
		super("Seed Chunk Finder", "Finds suspicious chunks using configurable server seed", ModuleCategory.BASEFINDING, 7L);
	}
	@Override
	public void init() {
		addSetting(serverSeed);
	}

}
