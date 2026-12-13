package dev.kapy.module.impl;

import dev.kapy.gui.AnimationMode;
import dev.kapy.gui.ClickGuiScreen;
import dev.kapy.gui.ThemePalette;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.module.impl.mode.BlurQuality;
import dev.kapy.module.impl.mode.FontChoice;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ColorPaletteSetting;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.NumberSetting;

import net.minecraft.client.Minecraft;

/**
 * Kapy+ - Settings for the client (CLIENT). This is the module shown as
 * "Kapy+" in the original jar; enabling it opens the ClickGUI screen and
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
	/** On-screen "Kc" button for touch devices (Pojav/Zalith/Android) with no Right Shift key. */
	public final BooleanSetting touchButton = new BooleanSetting("Touch Button", true);

	public ClickGUI() {
		// dataValue 39858171160094 in modules.json is the original packed
		// default; Right Shift is the open key (see KapyEntrypoint).
		super("Kapy+", "Settings for the client", ModuleCategory.CLIENT, 39858171160094L);
	}

	@Override
	public void init() {
		addSettings(accentColor, guiScale, windowAlpha, breathing, rgb, background, font, theme,
				blur, blurQuality, blurStrength, roundness, animations, msaa, preventClose, touchButton);
	}

	public int getAccentArgb() {
		if (rgb.isValue()) {
			long t = System.currentTimeMillis() % 3000;
			float hue = t / 3000f;
			// Manual HSV->RGB: java.awt is not available/reliable on Android JVMs
			// used by Pojav/Zalith launchers, so avoid java.awt entirely.
			return 0xFF000000 | hsvToRgb(hue, 0.6f, 1.0f);
		}
		return accentColor.getValue();
	}

	private static int hsvToRgb(float h, float s, float v) {
		float c = v * s;
		float x = c * (1f - Math.abs((h * 6f) % 2f - 1f));
		float m = v - c;
		float r = 0, g = 0, b = 0;
		switch ((int) (h * 6f) % 6) {
			case 0 -> { r = c; g = x; }
			case 1 -> { r = x; g = c; }
			case 2 -> { g = c; b = x; }
			case 3 -> { g = x; b = c; }
			case 4 -> { r = x; b = c; }
			default -> { r = c; b = x; }
		}
		return ((int) ((r + m) * 255f) << 16) | ((int) ((g + m) * 255f) << 8) | (int) ((b + m) * 255f);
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
