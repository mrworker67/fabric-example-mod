package com.kapy.client.hud;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.HudModule;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/**
 * Draws every enabled HUD module as a small dark card. Content is authored in
 * base units and drawn through the module's scale, so one card design works at
 * every size.
 */
public final class HudRenderer {
	/** Padding around the content, in base units. */
	public static final int PAD_X = 7;
	public static final int PAD_Y = 5;

	public static final int LABEL_HEIGHT = 9;
	public static final int ROW_GAP = 3;
	public static final int LINE_HEIGHT = 9;
	public static final int VALUE_ROW = LABEL_HEIGHT + ROW_GAP;

	private static final int SHADOW = 0x33000000;
	private static final int BORDER = 0xFF23232A;
	private static final int FILL = 0xF20A0A0C;
	private static final int SHEEN = 0x1AFFFFFF;
	private static final int ACCENT = 0xFF3A3A44;

	private HudRenderer() {
	}

	public record Layout(int x, int y, int width, int height, float scale) {
		public boolean contains(double mouseX, double mouseY) {
			return mouseX >= this.x && mouseX < this.x + this.width
					&& mouseY >= this.y && mouseY < this.y + this.height;
		}
	}

	public static List<HudModule> visibleModules() {
		return Modules.HUD_MODULES.stream().filter(HudModule::isEnabled).toList();
	}

	public static Layout layout(HudModule module, int screenWidth, int screenHeight) {
		float scale = module.scale.value().floatValue();
		int width = Math.round(module.contentWidth() * scale) + Math.round(PAD_X * 2.0F * scale);
		int height = Math.round(module.contentHeight() * scale) + Math.round(PAD_Y * 2.0F * scale);
		int freeX = Math.max(0, screenWidth - width);
		int freeY = Math.max(0, screenHeight - height);
		int x = (int) Math.round(module.x.value() / 100.0 * freeX);
		int y = (int) Math.round(module.y.value() / 100.0 * freeY);
		return new Layout(x, y, width, height, scale);
	}

	public static void render(GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null || minecraft.options.hideGui) {
			return;
		}

		int screenWidth = graphics.guiWidth();
		int screenHeight = graphics.guiHeight();
		for (HudModule module : visibleModules()) {
			draw(graphics, module, screenWidth, screenHeight);
		}
	}

	public static Layout draw(GuiGraphics graphics, HudModule module, int screenWidth, int screenHeight) {
		Layout layout = layout(module, screenWidth, screenHeight);
		if (module.background.value()) {
			drawCard(graphics, layout);
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(layout.x() + PAD_X * layout.scale(), layout.y() + PAD_Y * layout.scale());
		graphics.pose().scale(layout.scale(), layout.scale());
		module.renderContent(graphics, 0, 0);
		graphics.pose().popMatrix();
		return layout;
	}

	/**
	 * Rounded card with a soft drop shadow, a hairline edge, a top sheen and a
	 * thin accent strip on the left.
	 */
	private static void drawCard(GuiGraphics graphics, Layout layout) {
		int x = layout.x();
		int y = layout.y();
		int width = layout.width();
		int height = layout.height();

		KapyTheme.roundedRect(graphics, x + 1, y + 2, width, height, 6, SHADOW);
		KapyTheme.roundedRect(graphics, x, y, width, height, 6, BORDER);
		KapyTheme.roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, 5, FILL);

		graphics.fill(x + 5, y + 1, x + width - 5, y + 2, SHEEN);
		if (height > 14) {
			graphics.fill(x + 2, y + 4, x + 3, y + height - 4, ACCENT);
		}
	}

	/**
	 * Draws plain value text and returns its width, so callers can chain a dim
	 * unit or label straight after it.
	 */
	public static int text(GuiGraphics graphics, String text, int x, int y, int color) {
		Minecraft minecraft = Minecraft.getInstance();
		graphics.drawString(minecraft.font, text, x, y, color, false);
		return minecraft.font.width(text);
	}

	public static void label(GuiGraphics graphics, String text, int x, int y) {
		KapyTheme.trackedText(graphics, Minecraft.getInstance().font, text, x, y, KapyTheme.TEXT_DIM, 1);
	}

	/**
	 * A small rounded status dot, used by the ping readout.
	 */
	public static void dot(GuiGraphics graphics, int x, int y, int color) {
		KapyTheme.roundedRect(graphics, x, y, 5, 5, 2, color);
	}
}
