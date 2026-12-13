package dev.krypton.module.impl;

import dev.krypton.setting.BlockListSetting;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Tunnel Base Finder - Finds bases digging tunnel
 * Category: BASEFINDING (modules.json categoryOrdinal=3, original dataValue=5).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class TunnelBaseFinder extends Module {
	private final BlockListSetting storageBlocks = new BlockListSetting("Storage Blocks", java.util.List.of());
	private final NumberSetting minimumStorage = new NumberSetting("Minimum Storage", 1, 0, 64, 1);
	private final BooleanSetting spawners = new BooleanSetting("Spawners", false);
	private final BooleanSetting autoTotemBuy = new BooleanSetting("Auto Totem Buy", false);
	private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 0, 0, 8, 1);
	private final BooleanSetting autoMend = new BooleanSetting("Auto Mend", false);
	private final NumberSetting xpBottleSlot = new NumberSetting("Xp Bottle Slot", 0, 0, 8, 1);
	private final BooleanSetting discordNotification = new BooleanSetting("Discord Notification", false);
	private final StringSetting webhook = new StringSetting("Webhook", "");
	private final BooleanSetting totemCheck = new BooleanSetting("Totem Check", false);
	private final BooleanSetting autoSell = new BooleanSetting("Auto Sell", false);
	private final NumberSetting totemCheckTime = new NumberSetting("Totem Check Time", 200, 0, 1000, 10);

	public TunnelBaseFinder() {
		super("Tunnel Base Finder", "Finds bases digging tunnel", ModuleCategory.BASEFINDING, 5L);
	}
	@Override
	public void init() {
		addSetting(storageBlocks);
		addSetting(minimumStorage);
		addSetting(spawners);
		addSetting(autoTotemBuy);
		addSetting(totemSlot);
		addSetting(autoMend);
		addSetting(xpBottleSlot);
		addSetting(discordNotification);
		addSetting(webhook);
		addSetting(totemCheck);
		addSetting(autoSell);
		addSetting(totemCheckTime);
	}

}
