package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Sus Chunk Finder - Finds probable base locations using plant and amethyst growth
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=3).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SusChunkFinder extends Module {
	private final NumberSetting simulationDistance = new NumberSetting("Simulation Distance", 4, 0, 64, 1);
	private final NumberSetting sensitivity = new NumberSetting("Sensitivity", 1, 0, 10, 1);
	private final BooleanSetting smartAdjustment = new BooleanSetting("Smart Adjustment", false);
	private final BooleanSetting separateDetections = new BooleanSetting("Separate Detections", false);
	private final BooleanSetting kelp = new BooleanSetting("Kelp", false);
	private final ColorPaletteSetting kelpColor = new ColorPaletteSetting("Kelp Color", 0xFFFFFFFF);
	private final BooleanSetting caveVines = new BooleanSetting("Cave Vines", false);
	private final ColorPaletteSetting caveVinesColor = new ColorPaletteSetting("Cave Vines Color", 0xFFFFFFFF);
	private final BooleanSetting vines = new BooleanSetting("Vines", false);
	private final ColorPaletteSetting vinesColor = new ColorPaletteSetting("Vines Color", 0xFFFFFFFF);
	private final BooleanSetting amethyst = new BooleanSetting("Amethyst", false);
	private final ColorPaletteSetting amethystColor = new ColorPaletteSetting("Amethyst Color", 0xFFFFFFFF);
	private final BooleanSetting bamboo = new BooleanSetting("Bamboo", false);
	private final ColorPaletteSetting bambooColor = new ColorPaletteSetting("Bamboo Color", 0xFFFFFFFF);
	private final BooleanSetting cocoa = new BooleanSetting("Cocoa", false);
	private final ColorPaletteSetting cocoaColor = new ColorPaletteSetting("Cocoa Color", 0xFFFFFFFF);
	private final BooleanSetting beeNest = new BooleanSetting("Bee Nest", false);
	private final ColorPaletteSetting beeNestColor = new ColorPaletteSetting("Bee Nest Color", 0xFFFFFFFF);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final ColorPaletteSetting combinedColor = new ColorPaletteSetting("Combined Color", 0xFFFFFFFF);
	private final BooleanSetting holeFilter = new BooleanSetting("Hole Filter", false);
	private final NumberSetting holeDistance = new NumberSetting("Hole Distance", 4, 0, 64, 1);

	public SusChunkFinder() {
		super("Sus Chunk Finder", "Finds probable base locations using plant and amethyst growth", ModuleCategory.BASEFINDING, 3L);
	}
	@Override
	public void init() {
		addSetting(simulationDistance);
		addSetting(sensitivity);
		addSetting(smartAdjustment);
		addSetting(separateDetections);
		addSetting(kelp);
		addSetting(kelpColor);
		addSetting(caveVines);
		addSetting(caveVinesColor);
		addSetting(vines);
		addSetting(vinesColor);
		addSetting(amethyst);
		addSetting(amethystColor);
		addSetting(bamboo);
		addSetting(bambooColor);
		addSetting(cocoa);
		addSetting(cocoaColor);
		addSetting(beeNest);
		addSetting(beeNestColor);
		addSetting(alpha);
		addSetting(combinedColor);
		addSetting(holeFilter);
		addSetting(holeDistance);
	}

}
