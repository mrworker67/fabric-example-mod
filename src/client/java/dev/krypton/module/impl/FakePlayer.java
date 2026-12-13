package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * FakePlayer - Spawns a client-side fake player you can hit and interact with
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class FakePlayer extends Module {
	private final NumberSetting health = new NumberSetting("Health", 1, 0, 10, 1);
	private final BooleanSetting copyInventory = new BooleanSetting("Copy Inventory", false);
	private final BooleanSetting respawn = new BooleanSetting("Respawn", false);

	public FakePlayer() {
		super("FakePlayer", "Spawns a client-side fake player you can hit and interact with", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(health);
		addSetting(copyInventory);
		addSetting(respawn);
	}

}
