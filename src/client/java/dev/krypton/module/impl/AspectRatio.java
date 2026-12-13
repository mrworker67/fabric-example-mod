package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.AspectRatioPreset;
import dev.krypton.module.impl.mode.PresetMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Aspect Ratio - Stretches the world like playing on a different resolution
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AspectRatio extends Module {
	private final EnumSetting<PresetMode> mode = new EnumSetting<>("Mode", PresetMode.Preset, PresetMode.class);
	private final EnumSetting<AspectRatioPreset> ratio = new EnumSetting<>("Ratio", AspectRatioPreset.STRETCHED_4_3, AspectRatioPreset.class);
	private final NumberSetting stretchX = new NumberSetting("Stretch X", 1, 0, 10, 1);
	private final NumberSetting stretchY = new NumberSetting("Stretch Y", 1, 0, 10, 1);
	private final BooleanSetting stretchHand = new BooleanSetting("Stretch Hand", false);

	public AspectRatio() {
		super("Aspect Ratio", "Stretches the world like playing on a different resolution", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(ratio);
		addSetting(stretchX);
		addSetting(stretchY);
		addSetting(stretchHand);
	}

}
