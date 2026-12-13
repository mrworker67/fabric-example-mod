package dev.kapy.module.impl;

import dev.kapy.module.impl.mode.ShieldBreakerMode;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.KeybindSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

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
