package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.setting.OreListSetting;
import dev.kapy.setting.StringSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Ore Sim - Find ores using server seed
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class OreSim extends Module {
	private final StringSetting seed = new StringSetting("Seed", "");
	private final NumberSetting chunkRange = new NumberSetting("Chunk Range", 4, 0, 64, 1);
	private final BooleanSetting airCheckOnLoad = new BooleanSetting("Air Check On Load", false);
	private final BooleanSetting airCheckRecheck = new BooleanSetting("Air Check Recheck", false);
	private final BooleanSetting tracers = new BooleanSetting("Tracers", false);
	private final OreListSetting selectedOres = new OreListSetting("Selected Ores", java.util.List.of());

	public OreSim() {
		super("Ore Sim", "Find ores using server seed", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(seed);
		addSetting(chunkRange);
		addSetting(airCheckOnLoad);
		addSetting(airCheckRecheck);
		addSetting(tracers);
		addSetting(selectedOres);
	}

}
