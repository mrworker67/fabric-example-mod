package dev.krypton.module.impl;

import dev.krypton.animation.EasingMode;
import dev.krypton.module.impl.mode.FreeLookPerspective;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Free Look - Allows you to look around you without moving your head
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class FreeLook extends Module {
	private final EnumSetting<FreeLookPerspective> mode = new EnumSetting<>("Mode", FreeLookPerspective.Player, FreeLookPerspective.class);
	private final NumberSetting sensitivity = new NumberSetting("Sensitivity", 1, 0, 10, 1);
	private final EnumSetting<EasingMode> arrowLerp = new EnumSetting<>("Arrow Lerp", EasingMode.Normal, EasingMode.class);
	private final BooleanSetting lookThroughWalls = new BooleanSetting("Look Through Walls", false);
	private final BooleanSetting arrowKeys = new BooleanSetting("Arrow Keys", false);
	private final NumberSetting arrowSpeed = new NumberSetting("Arrow Speed", 1, 0, 10, 0.1);
	private final BooleanSetting invertKeyLogic = new BooleanSetting("Invert Key Logic", false);
	private final BooleanSetting holdMode = new BooleanSetting("Hold Mode", false);

	public FreeLook() {
		super("Free Look", "Allows you to look around you without moving your head", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(sensitivity);
		addSetting(arrowLerp);
		addSetting(lookThroughWalls);
		addSetting(arrowKeys);
		addSetting(arrowSpeed);
		addSetting(invertKeyLogic);
		addSetting(holdMode);
	}

}
