package com.kapy.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Shared visual language for Kapy's interface.
 *
 * <p>A restrained near-black surface stack with a cold blue accent and a
 * violet counter-tone. Every shape is anti-aliased by coverage, so rounded
 * corners blend into whatever sits behind them instead of stepping.</p>
 */
public final class KapyTheme {
	// ---- Surfaces -------------------------------------------------------
	public static final int BACKDROP_TOP = 0x06070B;
	public static final int BACKDROP_BOTTOM = 0x0D0F16;
	public static final int WINDOW = 0xFF0A0B10;
	public static final int WINDOW_EDGE = 0xFF23252F;
	public static final int SIDEBAR = 0xFF0C0D13;
	public static final int SIDEBAR_BORDER = 0xFF1B1D26;
	public static final int PANEL = 0xFF0F1016;
	public static final int PANEL_BORDER = 0xFF20222C;
	public static final int CARD = 0xFF15161D;
	public static final int CARD_BORDER = 0xFF23252F;
	public static final int CARD_HOVER = 0xFF1B1D26;
	public static final int CARD_SELECTED = 0xFF171D2B;
	public static final int HOVER = 0xFF1B1D26;
	public static final int SELECTED = 0xFF171D2B;
	public static final int FIELD = 0xFF101118;
	public static final int FIELD_FOCUS = 0xFF131620;
	public static final int DIVIDER = 0xFF1D1F28;

	// ---- Text -----------------------------------------------------------
	public static final int TEXT = 0xFFF3F4F9;
	public static final int TEXT_MUTED = 0xFF9A9DAC;
	public static final int TEXT_DIM = 0xFF5D606F;

	// ---- Accents --------------------------------------------------------
	public static final int ACCENT = 0xFF5B8CFF;
	public static final int ACCENT_HOVER = 0xFF83A8FF;
	public static final int ACCENT_DARK = 0xFF2A3F78;
	public static final int ACCENT_SOFT = 0x335B8CFF;
	public static final int ACCENT_GLOW = 0x1A5B8CFF;
	public static final int VIOLET = 0xFF9A6BFF;
	public static final int TOGGLE_OFF = 0xFF2B2D37;
	public static final int DANGER = 0xFFFF6B7D;
	public static final int SUCCESS = 0xFF62D9A0;

	private KapyTheme() {
	}

	// ---------------------------------------------------------------------
	// Shapes
	// ---------------------------------------------------------------------

	/**
	 * Filled rectangle with a smoothly rounded silhouette. Corner rows are
	 * anti-aliased with fractional coverage instead of hard steps.
	 */
	public static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0 || (color >>> 24) == 0) {
			return;
		}
		int corner = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			drawRow(graphics, x, y + row, width, inset(row, height, corner), color);
		}
	}

	/**
	 * Vertical two-colour gradient clipped to a rounded silhouette.
	 */
	public static void roundedGradient(GuiGraphics graphics, int x, int y, int width, int height, int radius,
			int topColor, int bottomColor) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int corner = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			float t = height <= 1 ? 0.0F : row / (float) (height - 1);
			int color = blend(topColor, bottomColor, t);
			drawRow(graphics, x, y + row, width, inset(row, height, corner), color);
		}
	}

	private static double inset(int row, int height, int corner) {
		if (corner <= 0) {
			return 0.0;
		}
		if (row < corner) {
			double dy = corner - row - 0.5;
			return corner - Math.sqrt(Math.max(0.0, (double) corner * corner - dy * dy));
		}
		if (row >= height - corner) {
			double dy = row + 0.5 - (height - corner);
			return corner - Math.sqrt(Math.max(0.0, (double) corner * corner - dy * dy));
		}
		return 0.0;
	}

	private static void drawRow(GuiGraphics graphics, int x, int y, int width, double inset, int color) {
		int base = (int) Math.floor(inset);
		double fraction = inset - base;
		int left = x + base;
		int right = x + width - base;
		if (right <= left) {
			return;
		}
		int alpha = (color >>> 24) & 0xFF;
		if (fraction <= 0.02 || alpha == 0 || right - left <= 2) {
			graphics.fill(left, y, right, y + 1, color);
			return;
		}
		graphics.fill(left + 1, y, right - 1, y + 1, color);
		int edgeAlpha = Math.max(1, Math.round((float) (alpha * (1.0 - fraction))));
		int edge = (edgeAlpha << 24) | (color & 0xFFFFFF);
		graphics.fill(left, y, left + 1, y + 1, edge);
		graphics.fill(right - 1, y, right, y + 1, edge);
	}

	/**
	 * A lifted surface with a soft shadow, a one-pixel border, an inner fill
	 * and a faint top sheen.
	 */
	public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int radius,
			int fill, int border) {
		if (width < 4 || height < 4) {
			roundedRect(graphics, x, y, width, height, radius, fill);
			return;
		}
		roundedRect(graphics, x + 1, y + 3, width - 2, height, radius, 0x38000000);
		roundedRect(graphics, x, y + 1, width, height - 1, radius, 0x4D000000);
		roundedRect(graphics, x, y, width, height, radius, border);
		roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(1, radius - 1), fill);
		if (width > radius * 2 + 2) {
			graphics.fill(x + radius, y + 1, x + width - radius, y + 2, 0x10FFFFFF);
		}
	}

	/**
	 * A soft halo around a rectangle, built from fading rounded layers.
	 */
	public static void glow(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color,
			int spread) {
		int alpha = (color >>> 24) & 0xFF;
		for (int layer = spread; layer >= 1; layer--) {
			int layerAlpha = Math.max(1, Math.round(alpha / (float) (layer * layer + 1)));
			roundedRect(graphics, x - layer, y - layer, width + layer * 2, height + layer * 2, radius + layer,
					(layerAlpha << 24) | (color & 0xFFFFFF));
		}
	}

	/**
	 * A compact accent edge, brightest at the top, used on selected rows.
	 */
	public static void accentBar(GuiGraphics graphics, int x, int y, int height, int color) {
		roundedGradient(graphics, x, y, 2, height, 1, color, withAlpha(color, 90));
	}

	/**
	 * A hairline rule that fades out toward both ends.
	 */
	public static void divider(GuiGraphics graphics, int x, int y, int width) {
		if (width <= 2) {
			return;
		}
		int half = width / 2;
		graphics.fillGradient(x, y, x + half, y + 1, 0x00FFFFFF, 0x1CFFFFFF);
		graphics.fillGradient(x + half, y, x + width, y + 1, 0x1CFFFFFF, 0x00FFFFFF);
	}

	// ---------------------------------------------------------------------
	// Text
	// ---------------------------------------------------------------------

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

	public static void trackedCentered(GuiGraphics graphics, Font font, String text, int centerX, int y, int color,
			int tracking) {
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

	public static void scaledText(GuiGraphics graphics, Font font, String text, int x, int y, float scale, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.drawString(font, text, 0, 0, color, false);
		graphics.pose().popMatrix();
	}

	public static void scaledComponentText(GuiGraphics graphics, Font font, Component text, int x, int y,
			float scale, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.drawString(font, text, 0, 0, color, false);
		graphics.pose().popMatrix();
	}

	// ---------------------------------------------------------------------
	// Colour helpers
	// ---------------------------------------------------------------------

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

	private static int channel(int color, int shift) {
		return (color >>> shift) & 0xFF;
	}

	// ---------------------------------------------------------------------
	// Misc
	// ---------------------------------------------------------------------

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
		if (width <= font.width(ellipsis)) {
			// Nothing useful fits; drawing "..." would overflow the budget.
			return "";
		}
		int limit = width - font.width(ellipsis);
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
}
