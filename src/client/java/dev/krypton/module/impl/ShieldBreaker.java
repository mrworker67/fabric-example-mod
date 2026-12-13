package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.ShieldBreakerMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Shield Breaker - Automatically breaks opponents shield
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class ShieldBreaker extends Module {
	private final EnumSetting<ShieldBreakerMode> mode = new EnumSetting<>("Mode", ShieldBreakerMode.Automatic, ShieldBreakerMode.class);
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
	private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 200, 0, 1000, 10);

	public ShieldBreaker() {
		super("Shield Breaker", "Automatically breaks opponents shield", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(activateKey);
		addSetting(switchBack);
		addSetting(switchDelay);
	}

}
