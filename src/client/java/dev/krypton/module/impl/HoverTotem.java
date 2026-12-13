package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Hover Totem - Equips a totem in offhand and optionally hotbar when hovering over one in inventory
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=35).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class HoverTotem extends Module {
	private final NumberSetting tickDelay = new NumberSetting("Tick Delay", 200, 0, 1000, 10);
	private final BooleanSetting hotbarTotem = new BooleanSetting("Hotbar Totem", false);
	private final NumberSetting hotbarSlot = new NumberSetting("Hotbar Slot", 0, 0, 8, 1);
	private final BooleanSetting autoSwitchToTotem = new BooleanSetting("Auto Switch To Totem", false);

	public HoverTotem() {
		super("Hover Totem", "Equips a totem in offhand and optionally hotbar when hovering over one in inventory", ModuleCategory.COMBAT, 35L);
	}
	@Override
	public void init() {
		addSetting(tickDelay);
		addSetting(hotbarTotem);
		addSetting(hotbarSlot);
		addSetting(autoSwitchToTotem);
	}

}
