package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Reconnect - Automatically reconnects when disconnected from a server
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoReconnect extends Module {
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final BooleanSetting hideButtons = new BooleanSetting("Hide Buttons", false);
	private final BooleanSetting sendOnJoin = new BooleanSetting("Send On Join", false);
	private final StringSetting joinCommand = new StringSetting("Join Command", "");

	public AutoReconnect() {
		super("Auto Reconnect", "Automatically reconnects when disconnected from a server", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(delay);
		addSetting(hideButtons);
		addSetting(sendOnJoin);
		addSetting(joinCommand);
	}

}
