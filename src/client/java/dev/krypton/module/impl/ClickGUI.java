package dev.krypton.module.impl;

import dev.krypton.gui.AnimationMode;
import dev.krypton.gui.ClickGuiScreen;
import dev.krypton.gui.ThemePalette;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;
import dev.krypton.module.impl.mode.BlurQuality;
import dev.krypton.module.impl.mode.FontChoice;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;

import net.minecraft.client.Minecraft;

/**
 * Krypton+ - Settings for the client (CLIENT). This is the module shown as
 * "Krypton+" in the original jar; enabling it opens the ClickGUI screen and
 * disabling it (closing the screen) restores the previous screen.
 * Settings mirror the original static fields.
 */
public class ClickGUI extends Module {
	public final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFF7A5CFF);
	public final NumberSetting guiScale = new NumberSetting("Gui Scale", 1, 0.5, 3, 0.25);
	public final NumberSetting windowAlpha = new NumberSetting("Window Alpha", 0.9, 0.1, 1, 0.05);
	public final BooleanSetting breathing = new BooleanSetting("Breathing", false);
	public final BooleanSetting rgb = new BooleanSetting("RGB", false);
	public final BooleanSetting background = new BooleanSetting("Background", true);
	public final EnumSetting<FontChoice> font = new EnumSetting<>("Font", FontChoice.Minecraft, FontChoice.class);
	public final EnumSetting<ThemePalette> theme = new EnumSetting<>("Theme", ThemePalette.GRAPHITE, ThemePalette.class);
	public final BooleanSetting blur = new BooleanSetting("Blur", true);
	public final EnumSetting<BlurQuality> blurQuality = new EnumSetting<>("Blur Quality", BlurQuality.Balanced, BlurQuality.class);
	public final NumberSetting blurStrength = new NumberSetting("Blur Strength", 8, 0, 32, 1);
	public final NumberSetting roundness = new NumberSetting("Roundness", 4, 0, 16, 1);
	public final EnumSetting<AnimationMode> animations = new EnumSetting<>("Animations", AnimationMode.Normal, AnimationMode.class);
	public final BooleanSetting msaa = new BooleanSetting("MSAA", true);
	private final BooleanSetting preventClose = new BooleanSetting("Prevent Close", false);

	public ClickGUI() {
		// dataValue 39858171160094 in modules.json is the original packed
		// default; Right Shift is the open key (see KryptonEntrypoint).
		super("Krypton+", "Settings for the client", ModuleCategory.CLIENT, 39858171160094L);
	}

	@Override
	public void init() {
		addSettings(accentColor, guiScale, windowAlpha, breathing, rgb, background, font, theme,
				blur, blurQuality, blurStrength, roundness, animations, msaa, preventClose);
	}

	public int getAccentArgb() {
		if (rgb.isValue()) {
			long t = System.currentTimeMillis() % 3000;
			float hue = t / 3000f;
			return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1.0f);
		}
		return accentColor.getValue();
	}

	public boolean isPreventClose() {
		return preventClose.isValue();
	}

	@Override
	public void onEnable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null) {
			mc.setScreen(new ClickGuiScreen());
		}
	}

	@Override
	public void onDisable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.screen instanceof ClickGuiScreen) {
			mc.setScreen(null);
		}
	}
}
