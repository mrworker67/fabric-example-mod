package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Spawner Protect - Automatically mines spawners when someone is close
 * Category: DONUT (modules.json categoryOrdinal=2, original dataValue=5).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SpawnerProtect extends Module {
	private final NumberSetting criticalDistance = new NumberSetting("Critical Distance", 4, 0, 64, 1);
	private final NumberSetting emergencyDistance = new NumberSetting("Emergency Distance", 4, 0, 64, 1);
	private final NumberSetting confirmationDelay = new NumberSetting("Confirmation Delay", 200, 0, 1000, 10);
	private final NumberSetting worldLoadDelay = new NumberSetting("World Load Delay", 200, 0, 1000, 10);
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);
	private final BooleanSetting clearInventory = new BooleanSetting("Clear Inventory", false);
	private final BooleanSetting storeInEchest = new BooleanSetting("Store In Echest", false);
	private final BooleanSetting blockBreakDetection = new BooleanSetting("Block Break Detection", false);
	private final NumberSetting breakThreshold = new NumberSetting("Break Threshold", 1, 0, 10, 1);
	private final StringSetting webhook = new StringSetting("Webhook", "");

	public SpawnerProtect() {
		super("Spawner Protect", "Automatically mines spawners when someone is close", ModuleCategory.DONUT, 5L);
	}
	@Override
	public void init() {
		addSetting(criticalDistance);
		addSetting(emergencyDistance);
		addSetting(confirmationDelay);
		addSetting(worldLoadDelay);
		addSetting(ignoreFriends);
		addSetting(clearInventory);
		addSetting(storeInEchest);
		addSetting(blockBreakDetection);
		addSetting(breakThreshold);
		addSetting(webhook);
	}

}
