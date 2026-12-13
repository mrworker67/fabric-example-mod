package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.AutoSellMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.ItemSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.SellItemSetSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Sell - Automatically Sells Chosen Item
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoSell extends Module {
	private final EnumSetting<AutoSellMode> mode = new EnumSetting<>("Mode", AutoSellMode.Sell, AutoSellMode.class);
	private final ItemSetting item = new ItemSetting("Item", "");
	private final SellItemSetSetting sellItems = new SellItemSetSetting("Sell Items", java.util.List.of());
	private final BooleanSetting quickDeliver = new BooleanSetting("Quick Deliver", false);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final StringSetting whoToSell = new StringSetting("Who To Sell", "");

	public AutoSell() {
		super("Auto Sell", "Automatically Sells Chosen Item", ModuleCategory.DONUT, 0L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(item);
		addSetting(sellItems);
		addSetting(quickDeliver);
		addSetting(delay);
		addSetting(whoToSell);
	}

}
