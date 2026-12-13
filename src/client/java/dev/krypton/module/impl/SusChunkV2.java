package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Sus Chunk V2 - Second take on finding probable base locations, with smart filtering of the noise
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=32).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SusChunkV2 extends Module {
	private final NumberSetting simulationDistance = new NumberSetting("Simulation Distance", 4, 0, 64, 1);
	private final ColorPaletteSetting chunkColor = new ColorPaletteSetting("Chunk Color", 0xFFFFFFFF);
	private final NumberSetting fillAlpha = new NumberSetting("Fill Alpha", 0.8, 0, 1, 0.05);
	private final BooleanSetting smartAdjustment = new BooleanSetting("Smart Adjustment", false);
	private final NumberSetting minFlag = new NumberSetting("Min Flag", 1, 0, 64, 1);
	private final BooleanSetting enclosure = new BooleanSetting("Enclosure", false);
	private final NumberSetting unknownAlpha = new NumberSetting("Unknown Alpha", 0.8, 0, 1, 0.05);
	private final BooleanSetting holeFilter = new BooleanSetting("Hole Filter", false);
	private final NumberSetting holeDistance = new NumberSetting("Hole Distance", 4, 0, 64, 1);

	public SusChunkV2() {
		super("Sus Chunk V2", "Second take on finding probable base locations, with smart filtering of the noise", ModuleCategory.BASEFINDING, 32L);
	}
	@Override
	public void init() {
		addSetting(simulationDistance);
		addSetting(chunkColor);
		addSetting(fillAlpha);
		addSetting(smartAdjustment);
		addSetting(minFlag);
		addSetting(enclosure);
		addSetting(unknownAlpha);
		addSetting(holeFilter);
		addSetting(holeDistance);
	}

}
