package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.NumberSetting;

import net.minecraft.client.gui.GuiGraphics;

/**
 * A small card drawn over the game. The horizontal and vertical settings are
 * percentages of the free space on screen, so 0 is flush left/top and 100 is
 * flush right/bottom at any resolution.
 */
public abstract class HudModule extends KapyModule {
	public final NumberSetting x = this.register(new NumberSetting("x", "Horizontal", 1.0, 0.0, 100.0, 0.5));
	public final NumberSetting y = this.register(new NumberSetting("y", "Vertical", 1.0, 0.0, 100.0, 0.5));
	public final NumberSetting scale = this.register(new NumberSetting("scale", "Scale", 1.0, 0.75, 2.0, 0.05));
	public final BooleanSetting background = this.register(new BooleanSetting("background", "Background", true));

	protected HudModule(String id, String name, String description, double defaultX, double defaultY) {
		this(KapyCategory.HUD, id, name, description, defaultX, defaultY);
	}

	/**
	 * A HUD card that lives in another category. It still shows up in the HUD
	 * editor, because the editor reads {@code Modules.HUD_MODULES} rather than
	 * the module's category.
	 */
	protected HudModule(KapyCategory category, String id, String name, String description,
			double defaultX, double defaultY) {
		super(category, id, name, description);
		this.x.set(defaultX);
		this.y.set(defaultY);
		// HUD elements start visible so a fresh install shows the overlay. This
		// must not save: construction happens inside ModuleManager.load(), before
		// the saved config is read, and that config still wins.
		this.applyLoadedEnabled(true);
	}

	/**
	 * True when the module paints its own card instead of the default one.
	 */
	public boolean customBackground() {
		return false;
	}

	/**
	 * Width of the content in pixels; the card adds its own padding around it.
	 */
	public abstract int contentWidth();

	public abstract int contentHeight();

	public abstract void renderContent(GuiGraphics graphics, int x, int y);
}
