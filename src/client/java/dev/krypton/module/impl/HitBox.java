package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * HitBox - Expands a player's hitbox.
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class HitBox extends Module {
	private final NumberSetting expand = new NumberSetting("Expand", 1, 0, 10, 1);
	private final BooleanSetting enableRender = new BooleanSetting("Enable Render", false);

	public HitBox() {
		super("HitBox", "Expands a player's hitbox.", ModuleCategory.COMBAT, 0L);
	}
	@Override
	public void init() {
		addSetting(expand);
		addSetting(enableRender);
	}

}
