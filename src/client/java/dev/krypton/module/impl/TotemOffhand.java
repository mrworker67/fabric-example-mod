package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Totem Offhand - Switches to your totem slot and offhands a totem if you dont have one already or if HP is low
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class TotemOffhand extends Module {
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final NumberSetting equipDelay = new NumberSetting("Equip Delay", 200, 0, 1000, 10);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final BooleanSetting healthCheck = new BooleanSetting("Health Check", false);
	private final NumberSetting healthThreshold = new NumberSetting("Health Threshold", 1, 0, 10, 1);

	public TotemOffhand() {
		super("Totem Offhand", "Switches to your totem slot and offhands a totem if you dont have one already or if HP is low", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(switchDelay);
		addSetting(equipDelay);
		addSetting(switchBack);
		addSetting(healthCheck);
		addSetting(healthThreshold);
	}

}
