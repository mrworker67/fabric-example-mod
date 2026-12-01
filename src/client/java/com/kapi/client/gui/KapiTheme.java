package com.kapi.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared colors and small drawing helpers for Kapi's monochrome interface.
 */
public final class KapiTheme {
	public static final int BACKDROP = 0xC8000000;
	public static final int PANEL = 0xFF0A0A0C;
	public static final int PANEL_BORDER = 0xFF1E1E23;
	public static final int SIDEBAR = 0xFF070709;
	public static final int SIDEBAR_BORDER = 0xFF151519;
	public static final int CARD = 0xFF0D0D10;
	public static final int CARD_BORDER = 0xFF19191F;
	public static final int DIVIDER = 0xFF1A1A1F;
	public static final int TEXT = 0xFFF4F4F6;
	public static final int TEXT_MUTED = 0xFF8C8C96;
	public static final int TEXT_DIM = 0xFF5A5A63;
	public static final int HOVER = 0xFF121216;
	public static final int SELECTED = 0xFF18181D;
	public static final int ACCENT = 0xFFF4F4F6;

	private KapiTheme() {
	}

	/**
	 * Draws a filled rectangle with rounded corners.
	 */
	public static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		int corner = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			int inset = 0;
			if (row < corner) {
				double distance = corner - row - 0.5;
				inset = (int) Math.round(corner - Math.sqrt(Math.max(0.0, (double) corner * corner - distance * distance)));
			} else if (row >= height - corner) {
				double distance = row + 0.5 - (height - corner);
				inset = (int) Math.round(corner - Math.sqrt(Math.max(0.0, (double) corner * corner - distance * distance)));
			}
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
		}
	}

	/**
	 * Draws text with extra space between every character.
	 */
	public static void trackedText(GuiGraphics graphics, Font font, String text, int x, int y, int color, int tracking) {
		int cursor = x;
		for (int i = 0; i < text.length(); i++) {
			String character = String.valueOf(text.charAt(i));
			graphics.drawString(font, character, cursor, y, color, false);
			cursor += font.width(character) + tracking;
		}
	}

	public static int trackedWidth(Font font, String text, int tracking) {
		if (text.isEmpty()) {
			return 0;
		}
		int width = tracking * (text.length() - 1);
		for (int i = 0; i < text.length(); i++) {
			width += font.width(String.valueOf(text.charAt(i)));
		}
		return width;
	}

	public static void trackedCentered(GuiGraphics graphics, Font font, String text, int centerX, int y, int color, int tracking) {
		trackedText(graphics, font, text, centerX - trackedWidth(font, text, tracking) / 2, y, color, tracking);
	}

	public static void scaledTrackedText(GuiGraphics graphics, Font font, String text, int x, int y, float scale, int color, int tracking) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		trackedText(graphics, font, text, 0, 0, color, tracking);
		graphics.pose().popMatrix();
	}

	/**
	 * Draws a small centered diamond, used as the interface's mark.
	 */
	public static void diamond(GuiGraphics graphics, int centerX, int centerY, int size, int color) {
		int top = centerY - size / 2;
		for (int row = 0; row < size; row++) {
			int half = Math.min(row, size - 1 - row);
			int width = half * 2 + 1;
			graphics.fill(centerX - width / 2, top + row, centerX - width / 2 + width, top + row + 1, color);
		}
	}
}
