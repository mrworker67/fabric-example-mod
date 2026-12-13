package dev.krypton.module.impl;

import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Anchor Macro - Automatically blows up respawn anchors for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AnchorMacro extends Module {
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final NumberSetting glowstoneDelay = new NumberSetting("Glowstone Delay", 200, 0, 1000, 10);
	private final NumberSetting explodeDelay = new NumberSetting("Explode Delay", 200, 0, 1000, 10);
	private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 0, 0, 8, 1);

	public AnchorMacro() {
		super("Anchor Macro", "Automatically blows up respawn anchors for you", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(switchDelay);
		addSetting(glowstoneDelay);
		addSetting(explodeDelay);
		addSetting(totemSlot);
	}

}
