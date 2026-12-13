package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Hole ESP - Shows holes to check if someone has already found the base
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=16).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class HoleESP extends Module {
	private final NumberSetting renderDistance = new NumberSetting("Render Distance", 4, 0, 64, 1);
	private final NumberSetting minDepth = new NumberSetting("Min Depth", 1, 0, 64, 1);
	private final BooleanSetting n1x1Holes = new BooleanSetting("N1x1 Holes", false);
	private final BooleanSetting n3x1Holes = new BooleanSetting("N3x1 Holes", false);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);

	public HoleESP() {
		super("Hole ESP", "Shows holes to check if someone has already found the base", ModuleCategory.BASEFINDING, 16L);
	}
	@Override
	public void init() {
		addSetting(renderDistance);
		addSetting(minDepth);
		addSetting(n1x1Holes);
		addSetting(n3x1Holes);
		addSetting(alpha);
	}

}
