package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Key Pearl - Switches to an ender pearl and throws it when you press a bind
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class KeyPearl extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);
	private final BooleanSetting silentSwitch = new BooleanSetting("Silent Switch", false);

	public KeyPearl() {
		super("Key Pearl", "Switches to an ender pearl and throws it when you press a bind", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(delay);
		addSetting(switchBack);
		addSetting(switchDelay);
		addSetting(silentSwitch);
	}

}
