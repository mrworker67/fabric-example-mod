package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.ProxyType;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Proxy - Routes your Minecraft connection through a SOCKS proxy server.
 * Category: CLIENT (modules.json categoryOrdinal=5, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class Proxy extends Module {
	private final StringSetting host = new StringSetting("Host", "");
	private final StringSetting port = new StringSetting("Port", "");
	private final EnumSetting<ProxyType> type = new EnumSetting<>("Type", ProxyType.SOCKS4, ProxyType.class);
	private final StringSetting username = new StringSetting("Username", "");
	private final StringSetting password = new StringSetting("Password", "");

	public Proxy() {
		super("Proxy", "Routes your Minecraft connection through a SOCKS proxy server.", ModuleCategory.CLIENT, 0L);
	}
	@Override
	public void init() {
		addSetting(host);
		addSetting(port);
		addSetting(type);
		addSetting(username);
		addSetting(password);
	}

}
