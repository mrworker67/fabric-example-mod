package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Jump Circles - Renders text ring at jump positions
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class JumpCircles extends Module {
	private final NumberSetting liveTime = new NumberSetting("Live Time", 200, 0, 1000, 10);
	private final NumberSetting scale = new NumberSetting("Scale", 1, 0.5, 3, 0.25);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final NumberSetting spinSpeed = new NumberSetting("Spin Speed", 1, 0, 10, 0.1);
	private final BooleanSetting fadeOut = new BooleanSetting("Fade Out", false);
	private final BooleanSetting shrink = new BooleanSetting("Shrink", false);

	public JumpCircles() {
		super("Jump Circles", "Renders text ring at jump positions", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(liveTime);
		addSetting(scale);
		addSetting(alpha);
		addSetting(spinSpeed);
		addSetting(fadeOut);
		addSetting(shrink);
	}

}
