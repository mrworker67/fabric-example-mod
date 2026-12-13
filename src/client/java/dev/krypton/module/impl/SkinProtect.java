package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.StringSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Skin Protect - Changes player skins to a specified player's skin
 * Category: MISC (modules.json categoryOrdinal=1, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class SkinProtect extends Module {
	private final StringSetting skinOwner = new StringSetting("Skin Owner", "");
	private final BooleanSetting changeOwnSkin = new BooleanSetting("Change Own Skin", false);
	private final BooleanSetting changeOthersSkin = new BooleanSetting("Change Others Skin", false);

	public SkinProtect() {
		super("Skin Protect", "Changes player skins to a specified player's skin", ModuleCategory.MISC, 0L);
	}
	@Override
	public void init() {
		addSetting(skinOwner);
		addSetting(changeOwnSkin);
		addSetting(changeOthersSkin);
	}

}
