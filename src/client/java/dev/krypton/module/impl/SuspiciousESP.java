package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Suspicious ESP - Detects suspicious entities and blocks
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=10).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SuspiciousESP extends Module {
	private final BooleanSetting wanderingTraders = new BooleanSetting("Wandering Traders", false);
	private final BooleanSetting villagers = new BooleanSetting("Villagers", false);
	private final BooleanSetting llamas = new BooleanSetting("Llamas", false);
	private final BooleanSetting pillagers = new BooleanSetting("Pillagers", false);
	private final BooleanSetting deepslate = new BooleanSetting("Deepslate", false);
	private final BooleanSetting rotatedDeepslate = new BooleanSetting("Rotated Deepslate", false);
	private final BooleanSetting vines = new BooleanSetting("Vines", false);
	private final BooleanSetting kelp = new BooleanSetting("Kelp", false);
	private final BooleanSetting amethystClusters = new BooleanSetting("Amethyst Clusters", false);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final BooleanSetting tracers = new BooleanSetting("Tracers", false);
	private final NumberSetting renderDistance = new NumberSetting("Render Distance", 4, 0, 64, 1);
	private final NumberSetting deepslateMinY = new NumberSetting("Deepslate Min Y", 1, 0, 64, 1);
	private final NumberSetting deepslateMaxY = new NumberSetting("Deepslate Max Y", 1, 0, 64, 1);

	public SuspiciousESP() {
		super("Suspicious ESP", "Detects suspicious entities and blocks", ModuleCategory.BASEFINDING, 10L);
	}
	@Override
	public void init() {
		addSetting(wanderingTraders);
		addSetting(villagers);
		addSetting(llamas);
		addSetting(pillagers);
		addSetting(deepslate);
		addSetting(rotatedDeepslate);
		addSetting(vines);
		addSetting(kelp);
		addSetting(amethystClusters);
		addSetting(alpha);
		addSetting(tracers);
		addSetting(renderDistance);
		addSetting(deepslateMinY);
		addSetting(deepslateMaxY);
	}

}
