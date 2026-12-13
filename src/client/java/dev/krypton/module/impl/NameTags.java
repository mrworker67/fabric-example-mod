package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Name Tags - Displays customizable nametags above players and items
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class NameTags extends Module {
	private final BooleanSetting players = new BooleanSetting("Players", false);
	private final BooleanSetting items = new BooleanSetting("Items", false);
	private final BooleanSetting spawners = new BooleanSetting("Spawners", false);
	private final NumberSetting scale = new NumberSetting("Scale", 1, 0.5, 3, 0.25);
	private final BooleanSetting distanceScaling = new BooleanSetting("Distance Scaling", false);
	private final NumberSetting minScale = new NumberSetting("Min Scale", 1, 0.5, 3, 0.25);
	private final BooleanSetting ignoreSelf = new BooleanSetting("Ignore Self", false);
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);
	private final NumberSetting maxRange = new NumberSetting("Max Range", 4, 0, 64, 1);
	private final BooleanSetting health = new BooleanSetting("Health", false);
	private final BooleanSetting ping = new BooleanSetting("Ping", false);
	private final BooleanSetting showDistance = new BooleanSetting("Show Distance", false);
	private final BooleanSetting showArmor = new BooleanSetting("Show Armor", false);
	private final ColorPaletteSetting nameColor = new ColorPaletteSetting("Name Color", 0xFFFFFFFF);
	private final ColorPaletteSetting friendColor = new ColorPaletteSetting("Friend Color", 0xFFFFFFFF);
	private final ColorPaletteSetting spawnerColor = new ColorPaletteSetting("Spawner Color", 0xFFFFFFFF);
	private final ColorPaletteSetting backgroundColor = new ColorPaletteSetting("Background Color", 0xFFFFFFFF);

	public NameTags() {
		super("Name Tags", "Displays customizable nametags above players and items", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(players);
		addSetting(items);
		addSetting(spawners);
		addSetting(scale);
		addSetting(distanceScaling);
		addSetting(minScale);
		addSetting(ignoreSelf);
		addSetting(ignoreFriends);
		addSetting(maxRange);
		addSetting(health);
		addSetting(ping);
		addSetting(showDistance);
		addSetting(showArmor);
		addSetting(nameColor);
		addSetting(friendColor);
		addSetting(spawnerColor);
		addSetting(backgroundColor);
	}

}
