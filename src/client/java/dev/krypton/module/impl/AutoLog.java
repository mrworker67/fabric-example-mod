package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Log - Automatically logs off when someone is near you
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoLog extends Module {
	private final NumberSetting playerDistance = new NumberSetting("Player Distance", 4, 0, 64, 1);
	private final StringSetting webhook = new StringSetting("Webhook", "");
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);

	public AutoLog() {
		super("Auto Log", "Automatically logs off when someone is near you", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(playerDistance);
		addSetting(webhook);
		addSetting(ignoreFriends);
	}

}
