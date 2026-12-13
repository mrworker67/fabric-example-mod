package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.FakePayTrigger;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Fake Pay - Sends a fake pay message in chat
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class FakePay extends Module {
	private final EnumSetting<FakePayTrigger> trigger = new EnumSetting<>("Trigger", FakePayTrigger.Command, FakePayTrigger.class);
	private final StringSetting player = new StringSetting("Player", "");
	private final StringSetting amount = new StringSetting("Amount", "");
	private final KeybindSetting activateKey = new KeybindSetting("Activate Key", -1, false);
	private final BooleanSetting fakeStatsCompat = new BooleanSetting("Fake Stats Compat", false);
	private final BooleanSetting actionBar = new BooleanSetting("Action Bar", false);

	public FakePay() {
		super("Fake Pay", "Sends a fake pay message in chat", ModuleCategory.DONUT, 0L);
	}
	@Override
	public void init() {
		addSetting(trigger);
		addSetting(player);
		addSetting(amount);
		addSetting(activateKey);
		addSetting(fakeStatsCompat);
		addSetting(actionBar);
	}

}
