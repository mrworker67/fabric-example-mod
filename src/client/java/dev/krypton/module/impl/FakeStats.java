package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.ServerType;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.StringListSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Fake Stats - Fake statistics on scoreboard
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class FakeStats extends Module {
	private final EnumSetting<ServerType> server = new EnumSetting<>("Server", ServerType.Donut, ServerType.class);
	private final StringSetting money = new StringSetting("Money", "");
	private final StringSetting shards = new StringSetting("Shards", "");
	private final StringSetting kills = new StringSetting("Kills", "");
	private final StringSetting deaths = new StringSetting("Deaths", "");
	private final StringSetting playtime = new StringSetting("Playtime", "");
	private final StringListSetting rules = new StringListSetting("Rules", java.util.List.of());

	public FakeStats() {
		super("Fake Stats", "Fake statistics on scoreboard", ModuleCategory.DONUT, 0L);
	}
	@Override
	public void init() {
		addSetting(server);
		addSetting(money);
		addSetting(shards);
		addSetting(kills);
		addSetting(deaths);
		addSetting(playtime);
		addSetting(rules);
	}

}
