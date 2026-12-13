package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.AimTargetPart;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.ItemSetting;
import dev.krypton.setting.NumberRangeSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Aim Assist - Automatically aims at players for you
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=2).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AimAssist extends Module {
	private final BooleanSetting onlySlot = new BooleanSetting("Only Slot", false);
	private final NumberSetting slot = new NumberSetting("Slot", 0, 0, 8, 1);
	private final BooleanSetting onlyItem = new BooleanSetting("Only Item", false);
	private final ItemSetting item = new ItemSetting("Item", "");
	private final BooleanSetting onLeftClick = new BooleanSetting("On Left Click", false);
	private final EnumSetting<AimTargetPart> aimAt = new EnumSetting<>("Aim At", AimTargetPart.Head, AimTargetPart.class);
	private final BooleanSetting stopAtTargetVert = new BooleanSetting("Stop At Target Vert", false);
	private final BooleanSetting stopAtTargetHoriz = new BooleanSetting("Stop At Target Horiz", false);
	private final NumberSetting radius = new NumberSetting("Radius", 4, 0, 64, 1);
	private final NumberSetting fov = new NumberSetting("Fov", 90, 10, 180, 5);
	private final NumberRangeSetting verticalSpeed = new NumberRangeSetting("Vertical Speed", 0, 10, 0, 100, 1);
	private final NumberRangeSetting horizontalSpeed = new NumberRangeSetting("Horizontal Speed", 0, 10, 0, 100, 1);
	private final BooleanSetting onlyInFov = new BooleanSetting("Only In Fov", false);
	private final BooleanSetting onlyIfExposed = new BooleanSetting("Only If Exposed", false);
	private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", false);
	private final BooleanSetting horizontal = new BooleanSetting("Horizontal", false);
	private final BooleanSetting vertical = new BooleanSetting("Vertical", false);

	public AimAssist() {
		super("Aim Assist", "Automatically aims at players for you", ModuleCategory.COMBAT, 2L);
	}
	@Override
	public void init() {
		addSetting(onlySlot);
		addSetting(slot);
		addSetting(onlyItem);
		addSetting(item);
		addSetting(onLeftClick);
		addSetting(aimAt);
		addSetting(stopAtTargetVert);
		addSetting(stopAtTargetHoriz);
		addSetting(radius);
		addSetting(fov);
		addSetting(verticalSpeed);
		addSetting(horizontalSpeed);
		addSetting(onlyInFov);
		addSetting(onlyIfExposed);
		addSetting(ignoreFriends);
		addSetting(horizontal);
		addSetting(vertical);
	}

}
