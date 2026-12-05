package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.hud.HudRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class FpsModule extends HudModule {
	public FpsModule() {
		super("fps", "FPS", "Shows the current frame rate.", 1.0, 1.0);
	}

	@Override
	public int contentWidth() {
		return 46;
	}

	@Override
	public int contentHeight() {
		return HudRenderer.LABEL_HEIGHT + HudRenderer.ROW_GAP + HudRenderer.LINE_HEIGHT;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		HudRenderer.label(graphics, "FPS", x, y);
		HudRenderer.text(graphics, String.valueOf(Minecraft.getInstance().getFps()),
				x, y + HudRenderer.VALUE_ROW, KapyTheme.TEXT);
	}
}
