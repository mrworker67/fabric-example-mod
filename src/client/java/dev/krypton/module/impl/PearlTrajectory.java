package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Pearl Trajectory - Predicts projectile trajectory with landing indicator
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class PearlTrajectory extends Module {
	private final ColorPaletteSetting lineColor = new ColorPaletteSetting("Line Color", 0xFFFFFFFF);
	private final ColorPaletteSetting fillColor = new ColorPaletteSetting("Fill Color", 0xFFFFFFFF);
	private final BooleanSetting accentColor = new BooleanSetting("Accent Color", false);
	private final BooleanSetting landingBox = new BooleanSetting("Landing Box", false);
	private final BooleanSetting crosshair = new BooleanSetting("Crosshair", false);
	private final BooleanSetting beam = new BooleanSetting("Beam", false);
	private final NumberSetting beamHeight = new NumberSetting("Beam Height", 1, 0, 10, 1);
	private final BooleanSetting gradient = new BooleanSetting("Gradient", false);
	private final BooleanSetting entityDetection = new BooleanSetting("Entity Detection", false);
	private final BooleanSetting otherPlayers = new BooleanSetting("Other Players", false);

	public PearlTrajectory() {
		super("Pearl Trajectory", "Predicts projectile trajectory with landing indicator", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(lineColor);
		addSetting(fillColor);
		addSetting(accentColor);
		addSetting(landingBox);
		addSetting(crosshair);
		addSetting(beam);
		addSetting(beamHeight);
		addSetting(gradient);
		addSetting(entityDetection);
		addSetting(otherPlayers);
	}

}
