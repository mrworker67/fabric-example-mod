package dev.krypton.module.impl;

import dev.krypton.module.impl.mode.TotemTriggerMode;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Auto Inv Totem - Automatically equips a totem in your offhand and main hand if empty
 * Category: COMBAT (modules.json categoryOrdinal=0, original dataValue=36).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class AutoInvTotem extends Module {
	private final EnumSetting<TotemTriggerMode> mode = new EnumSetting<>("Mode", TotemTriggerMode.ALWAYS, TotemTriggerMode.class);
	private final NumberSetting delay = new NumberSetting("Delay", 200, 0, 1000, 10);
	private final BooleanSetting hotbar = new BooleanSetting("Hotbar", false);
	private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 0, 0, 8, 1);
	private final BooleanSetting autoSwitch = new BooleanSetting("Auto Switch", false);
	private final BooleanSetting forceTotem = new BooleanSetting("Force Totem", false);
	private final BooleanSetting autoOpen = new BooleanSetting("Auto Open", false);
	private final NumberSetting stayOpenFor = new NumberSetting("Stay Open For", 1, 0, 10, 1);

	public AutoInvTotem() {
		super("Auto Inv Totem", "Automatically equips a totem in your offhand and main hand if empty", ModuleCategory.COMBAT, 36L);
	}
	@Override
	public void init() {
		addSetting(mode);
		addSetting(delay);
		addSetting(hotbar);
		addSetting(totemSlot);
		addSetting(autoSwitch);
		addSetting(forceTotem);
		addSetting(autoOpen);
		addSetting(stayOpenFor);
	}

}
