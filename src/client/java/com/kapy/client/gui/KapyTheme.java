package com.kapy.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Shared visual language for Kapy's interface.
 *
 * <p>The interface is a dark, layered surface stack: a near-black window,
 * slightly lifted panels, cards one step lighter again, and a restrained
 * electric-blue accent. Keeping those values here means the ClickGUI, the HUD
 * editor and the in-game HUD cards stay visually identical.</p>
 */
public final class KapyTheme {
	public static final int BACKDROP = 0xE608090E;
	public static final int WINDOW = 0xFF090A0F;
	public static final int WINDOW_EDGE = 0xFF272936;
	public static final int SIDEBAR = 0xFF0C0D13;
	public static final int SIDEBAR_BORDER = 0xFF1D1F2A;
	public static final int PANEL = 0xFF111218;
	public static final int PANEL_BORDER = 0xFF272936;
	public static final int CARD = 0xFF191A22;
	public static final int CARD_BORDER = 0xFF272936;
	public static final int CARD_HOVER = 0xFF20222D;
	public static final int CARD_SELECTED = 0xFF1B2233;
	public static final int HOVER = 0xFF20222D;
	public static final int SELECTED = 0xFF1B2233;
	public static final int DIVIDER = 0xFF20222B;
	public static final int TEXT = 0xFFF4F5FA;
	public static final int TEXT_MUTED = 0xFF9295A5;
	public static final int TEXT_DIM = 0xFF5F6272;
	public static final int ACCENT = 0xFF4D7CFF;
	public static final int ACCENT_HOVER = 0xFF6B92FF;
	public static final int ACCENT_DARK = 0xFF2A427F;
	public static final int ACCENT_SOFT = 0x334D7CFF;
	public static final int TOGGLE_OFF = 0xFF343641;
	public static final int DANGER = 0xFFFF6B7D;
	public static final int SUCCESS = 0xFF62D9A0;

	private KapyTheme() {
	}

	/**
	 * Filled rectangle with a smoothly rounded silhouette.
	 */
	public static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}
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
	 * A lifted surface with a soft shadow, a one-pixel border and an inner fill.
	 */
	public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int radius,
			int fill, int border) {
		if (width < 4 || height < 4) {
			roundedRect(graphics, x, y, width, height, radius, fill);
			return;
		}
		roundedRect(graphics, x, y + 2, width, height, radius, 0x55000000);
		roundedRect(graphics, x, y, width, height, radius, border);
		roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(1, radius - 1), fill);
	}

	/**
	 * A compact accent edge used on selected navigation rows and cards.
	 */
	public static void accentBar(GuiGraphics graphics, int x, int y, int height, int color) {
		roundedRect(graphics, x, y, 2, height, 1, color);
	}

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

	public static void scaledTrackedText(GuiGraphics graphics, Font font, String text, int x, int y, float scale,
			int color, int tracking) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		trackedText(graphics, font, text, 0, 0, color, tracking);
		graphics.pose().popMatrix();
	}

	public static void scaledComponentText(GuiGraphics graphics, Font font, Component text, int x, int y, float scale, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.drawString(font, text, 0, 0, color, false);
		graphics.pose().popMatrix();
	}

	public static int blend(int from, int to, float amount) {
		float t = Math.max(0.0F, Math.min(1.0F, amount));
		int alpha = channel(from, 24) + Math.round((channel(to, 24) - channel(from, 24)) * t);
		int red = channel(from, 16) + Math.round((channel(to, 16) - channel(from, 16)) * t);
		int green = channel(from, 8) + Math.round((channel(to, 8) - channel(from, 8)) * t);
		int blue = channel(from, 0) + Math.round((channel(to, 0) - channel(from, 0)) * t);
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	public static int withAlpha(int color, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
	}

	public static int withAlpha(int color, float alpha) {
		return withAlpha(color, Math.round(alpha * 255.0F));
	}

	public static int brighten(int color, float amount) {
		int red = Math.min(255, Math.round(channel(color, 16) + (255 - channel(color, 16)) * amount));
		int green = Math.min(255, Math.round(channel(color, 8) + (255 - channel(color, 8)) * amount));
		int blue = Math.min(255, Math.round(channel(color, 0) + (255 - channel(color, 0)) * amount));
		return (channel(color, 24) << 24) | (red << 16) | (green << 8) | blue;
	}

	/**
	 * Fits a single line into a pixel budget with an ellipsis, preserving the
	 * caller's original string when it already fits.
	 */
	public static String fit(Font font, String text, int width) {
		if (text == null || text.isEmpty() || width <= 0) {
			return "";
		}
		if (font.width(text) <= width) {
			return text;
		}
		String ellipsis = "...";
		int limit = Math.max(0, width - font.width(ellipsis));
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (font.width(builder.toString() + character) > limit) {
				break;
			}
			builder.append(character);
		}
		return builder + ellipsis;
	}

	public static void diamond(GuiGraphics graphics, int centerX, int centerY, int size, int color) {
		int top = centerY - size / 2;
		for (int row = 0; row < size; row++) {
			int half = Math.min(row, size - 1 - row);
			int width = half * 2 + 1;
			graphics.fill(centerX - width / 2, top + row, centerX - width / 2 + width, top + row + 1, color);
		}
	}

	private static int channel(int color, int shift) {
		return (color >>> shift) & 0xFF;
	}
}
