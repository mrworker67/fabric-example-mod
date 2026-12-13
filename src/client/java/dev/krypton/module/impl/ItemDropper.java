package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.DropMode;
import dev.krypton.module.impl.mode.SellMode;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.ItemSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Item Dropper - Automatically drops chosen items from spawner
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=45).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class ItemDropper extends Module {
	private final EnumSetting<SellMode> from = new EnumSetting<>("From", SellMode.Spawner, SellMode.class);
	private final EnumSetting<DropMode> dropMode = new EnumSetting<>("Drop Mode", DropMode.Paged, DropMode.class);
	private final ItemSetting item = new ItemSetting("Item", "");
	private final NumberSetting batchDelay = new NumberSetting("Batch Delay", 200, 0, 1000, 10);
	private final NumberSetting pageAmount = new NumberSetting("Page Amount", 1, 0, 64, 1);
	private final NumberSetting pageSwitchDelay = new NumberSetting("Page Switch Delay", 200, 0, 1000, 10);

	public ItemDropper() {
		super("Item Dropper", "Automatically drops chosen items from spawner", ModuleCategory.DONUT, 45L);
	}
	@Override
	public void init() {
		addSetting(from);
		addSetting(dropMode);
		addSetting(item);
		addSetting(batchDelay);
		addSetting(pageAmount);
		addSetting(pageSwitchDelay);
	}

}
