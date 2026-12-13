package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * FPS Boost - Applies a reversible low-cost graphics preset to improve frame rate
 * Category: CLIENT (modules.json categoryOrdinal=5, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class FPSBoost extends Module {
	private final NumberSetting viewDistance = new NumberSetting("View Distance", 4, 0, 64, 1);
	private final BooleanSetting lowParticles = new BooleanSetting("Low Particles", false);
	private final BooleanSetting disableClouds = new BooleanSetting("Disable Clouds", false);
	private final BooleanSetting disableShadows = new BooleanSetting("Disable Shadows", false);

	public FPSBoost() {
		super("FPS Boost", "Applies a reversible low-cost graphics preset to improve frame rate", ModuleCategory.CLIENT, 0L);
	}
	@Override
	public void init() {
		addSetting(viewDistance);
		addSetting(lowParticles);
		addSetting(disableClouds);
		addSetting(disableShadows);
	}

}
