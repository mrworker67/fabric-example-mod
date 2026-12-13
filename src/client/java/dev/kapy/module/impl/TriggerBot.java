package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ItemSetting;
import dev.kapy.setting.NumberRangeSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Trigger Bot - Automatically hits players for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class TriggerBot extends Module {
	private final BooleanSetting onLeftClick = new BooleanSetting("On Left Click", false);
	private final NumberRangeSetting hitDelay = new NumberRangeSetting("Hit Delay", 0, 10, 0, 100, 1);
	private final BooleanSetting checkShield = new BooleanSetting("Check Shield", false);
	private final BooleanSetting onlyCrit = new BooleanSetting("Only Crit", false);
	private final BooleanSetting whileAscending = new BooleanSetting("While Ascending", false);
	private final BooleanSetting allEntities = new BooleanSetting("All Entities", false);
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);
	private final BooleanSetting samePlayer = new BooleanSetting("Same Player", false);
	private final BooleanSetting onlyItem = new BooleanSetting("Only Item", false);
	private final ItemSetting item = new ItemSetting("Item", "");

	public TriggerBot() {
		super("Trigger Bot", "Automatically hits players for you", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(onLeftClick);
		addSetting(hitDelay);
		addSetting(checkShield);
		addSetting(onlyCrit);
		addSetting(whileAscending);
		addSetting(allEntities);
		addSetting(ignoreFriends);
		addSetting(samePlayer);
		addSetting(onlyItem);
		addSetting(item);
	}

}
