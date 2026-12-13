package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.PlayerEspShape;
import dev.krypton.module.impl.mode.PlayerEspSide;
import dev.krypton.module.impl.mode.TracerOrigin;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Player ESP - Renders players through walls
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class PlayerESP extends Module {
	private final EnumSetting<PlayerEspShape> mode = new EnumSetting<>("Mode", PlayerEspShape.Box, PlayerEspShape.class);
	private final NumberSetting alpha = new NumberSetting("Alpha", 0.8, 0, 1, 0.05);
	private final NumberSetting lineWidth = new NumberSetting("Line Width", 1, 0, 10, 1);
	private final BooleanSetting fillRect = new BooleanSetting("Fill Rect", false);
	private final NumberSetting thickness = new NumberSetting("Thickness", 1, 0, 10, 1);
	private final BooleanSetting tracers = new BooleanSetting("Tracers", false);
	private final BooleanSetting flashOnDamage = new BooleanSetting("Flash On Damage", false);
	private final EnumSetting<TracerOrigin> tracerY = new EnumSetting<>("Tracer Y", TracerOrigin.Crosshair, TracerOrigin.class);
	private final EnumSetting<PlayerEspSide> healthbarPosition = new EnumSetting<>("Healthbar Position", PlayerEspSide.Left, PlayerEspSide.class);
	private final ColorPaletteSetting outlineColor = new ColorPaletteSetting("Outline Color", 0xFFFFFFFF);
	private final ColorPaletteSetting rectFill = new ColorPaletteSetting("Rect Fill", 0xFFFFFFFF);
	private final ColorPaletteSetting healthBarBackground = new ColorPaletteSetting("Health Bar Background", 0xFFFFFFFF);
	private final ColorPaletteSetting healthBarColor = new ColorPaletteSetting("Health Bar Color", 0xFFFFFFFF);

	public PlayerESP() {
		super("Player ESP", "Renders players through walls", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(alpha);
		addSetting(lineWidth);
		addSetting(fillRect);
		addSetting(thickness);
		addSetting(tracers);
		addSetting(flashOnDamage);
		addSetting(tracerY);
		addSetting(healthbarPosition);
		addSetting(outlineColor);
		addSetting(rectFill);
		addSetting(healthBarBackground);
		addSetting(healthBarColor);
	}

}
