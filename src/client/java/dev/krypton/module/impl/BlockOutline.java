package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.BlockEspMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Block Outline - Customizes the outline around the block you're looking at
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class BlockOutline extends Module {
	private final EnumSetting<BlockEspMode> style = new EnumSetting<>("Style", BlockEspMode.Shape, BlockEspMode.class);
	private final ColorPaletteSetting color = new ColorPaletteSetting("Color", 0xFFFFFFFF);
	private final NumberSetting width = new NumberSetting("Width", 1, 0, 10, 1);
	private final BooleanSetting rainbow = new BooleanSetting("Rainbow", false);
	private final NumberSetting rainbowSpeed = new NumberSetting("Rainbow Speed", 1, 0, 10, 0.1);
	private final BooleanSetting pulse = new BooleanSetting("Pulse", false);
	private final BooleanSetting fill = new BooleanSetting("Fill", false);
	private final ColorPaletteSetting fillPalette = new ColorPaletteSetting("Fill Palette", 0xFFFFFFFF);
	private final BooleanSetting fillFollowsColor = new BooleanSetting("Fill Follows Color", false);
	private final BooleanSetting smooth = new BooleanSetting("Smooth", false);

	public BlockOutline() {
		super("Block Outline", "Customizes the outline around the block you're looking at", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(style);
		addSetting(color);
		addSetting(width);
		addSetting(rainbow);
		addSetting(rainbowSpeed);
		addSetting(pulse);
		addSetting(fill);
		addSetting(fillPalette);
		addSetting(fillFollowsColor);
		addSetting(smooth);
	}

}
