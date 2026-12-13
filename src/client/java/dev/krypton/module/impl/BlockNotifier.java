package dev.krypton.module.impl;

import dev.krypton.setting.BlockListSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Block Notifier - Notifies you when specific blocks are detected
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class BlockNotifier extends Module {
	private final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFFFFFFFF);
	private final BlockListSetting blocks = new BlockListSetting("Blocks", java.util.List.of());
	private final PositionSetting position = new PositionSetting("Position", 10, 10);

	public BlockNotifier() {
		super("Block Notifier", "Notifies you when specific blocks are detected", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(accentColor);
		addSetting(blocks);
		addSetting(position);
	}

}
