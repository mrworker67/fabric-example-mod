package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Inventory HUD - Shows inventory slots with stack counts and durability
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class InventoryHUD extends Module {
	private final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFFFFFFFF);
	private final NumberSetting scale = new NumberSetting("Scale", 1, 0.5, 3, 0.25);
	private final BooleanSetting hotbar = new BooleanSetting("Hotbar", false);
	private final PositionSetting inventoryPosition = new PositionSetting("Inventory Position", 10, 10);

	public InventoryHUD() {
		super("Inventory HUD", "Shows inventory slots with stack counts and durability", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(accentColor);
		addSetting(scale);
		addSetting(hotbar);
		addSetting(inventoryPosition);
	}

}
