package dev.kapy.module.impl;

import dev.kapy.setting.KeybindSetting;
import dev.kapy.setting.StringSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Cord Snapper - Sends base coordinates to a Discord webhook
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class CordSnapper extends Module {
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final StringSetting webhook = new StringSetting("Webhook", "");

	public CordSnapper() {
		super("Cord Snapper", "Sends base coordinates to a Discord webhook", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(activateKey);
		addSetting(webhook);
	}

}
