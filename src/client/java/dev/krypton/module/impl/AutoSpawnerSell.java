package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ItemSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Spawner Sell - Automatically drops chosen items from spawner and sells them
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoSpawnerSell extends Module {
	private final ItemSetting item = new ItemSetting("Item", "");
	private final NumberSetting dropDelay = new NumberSetting("Drop Delay", 200, 0, 1000, 10);
	private final NumberSetting pageAmount = new NumberSetting("Page Amount", 1, 0, 64, 1);
	private final NumberSetting pageSwitchDelay = new NumberSetting("Page Switch Delay", 200, 0, 1000, 10);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final StringSetting deliverTo = new StringSetting("Deliver To", "");
	private final StringSetting minDeliveryLeft = new StringSetting("Min Delivery Left", "");
	private final BooleanSetting autoClear = new BooleanSetting("Auto Clear", false);
	private final NumberSetting clearThreshold = new NumberSetting("Clear Threshold", 1, 0, 10, 1);
	private final BooleanSetting quickDeliver = new BooleanSetting("Quick Deliver", false);

	public AutoSpawnerSell() {
		super("Auto Spawner Sell", "Automatically drops chosen items from spawner and sells them", ModuleCategory.DONUT, 0L);
	}
	@Override
	public void init() {
		addSetting(item);
		addSetting(dropDelay);
		addSetting(pageAmount);
		addSetting(pageSwitchDelay);
		addSetting(delay);
		addSetting(deliverTo);
		addSetting(minDeliveryLeft);
		addSetting(autoClear);
		addSetting(clearThreshold);
		addSetting(quickDeliver);
	}

}
