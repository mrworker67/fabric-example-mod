package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Crystal - Automatically crystals fast for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=144).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoCrystal extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final BooleanSetting stopOnKill = new BooleanSetting("Stop On Kill", false);
	private final BooleanSetting fakePunch = new BooleanSetting("Fake Punch", false);
	private final BooleanSetting damageTick = new BooleanSetting("Damage Tick", false);
	private final NumberSetting placeDelay = new NumberSetting("Place Delay", 200, 0, 1000, 10);
	private final NumberSetting breakDelay = new NumberSetting("Break Delay", 200, 0, 1000, 10);

	public AutoCrystal() {
		super("Auto Crystal", "Automatically crystals fast for you", ModuleCategory.COMBAT, 144L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(stopOnKill);
		addSetting(fakePunch);
		addSetting(damageTick);
		addSetting(placeDelay);
		addSetting(breakDelay);
	}

}
