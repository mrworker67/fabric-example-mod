package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Key Wind Charge - Uses Wind Charge when you press the assigned key.
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class KeyWindCharge extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final NumberSetting useDelay = new NumberSetting("Use Delay", 200, 0, 1000, 10);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final BooleanSetting silentSwitch = new BooleanSetting("Silent Switch", false);

	public KeyWindCharge() {
		super("Key Wind Charge", "Uses Wind Charge when you press the assigned key.", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(useDelay);
		addSetting(switchBack);
		addSetting(switchDelay);
		addSetting(silentSwitch);
	}

}
