package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Discord Presence - Displays Krypton as your presence on Discord.
 * Category: CLIENT (modules.json categoryOrdinal=5, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class DiscordPresence extends Module {
	private final BooleanSetting showServer = new BooleanSetting("Show Server", false);

	public DiscordPresence() {
		super("Discord Presence", "Displays Krypton as your presence on Discord.", ModuleCategory.CLIENT, 0L);
	}
	@Override
	public void init() {
		addSetting(showServer);
	}

}
