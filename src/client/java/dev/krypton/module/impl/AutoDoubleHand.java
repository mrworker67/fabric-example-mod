package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Double Hand - Automatically manages totems in offhand
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoDoubleHand extends Module {
	private final BooleanSetting checkShield = new BooleanSetting("Check Shield", false);
	private final BooleanSetting onPop = new BooleanSetting("On Pop", false);
	private final BooleanSetting onHealth = new BooleanSetting("On Health", false);
	private final BooleanSetting doubleHandOnAir = new BooleanSetting("Double Hand On Air", false);
	private final NumberSetting health = new NumberSetting("Health", 1, 0, 10, 1);

	public AutoDoubleHand() {
		super("Auto Double Hand", "Automatically manages totems in offhand", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(checkShield);
		addSetting(onPop);
		addSetting(onHealth);
		addSetting(doubleHandOnAir);
		addSetting(health);
	}

}
