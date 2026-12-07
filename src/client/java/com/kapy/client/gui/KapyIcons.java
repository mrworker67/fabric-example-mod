package com.kapy.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Small, dependency-free category glyphs drawn with GUI rectangles. They scale
 * with the sidebar and inherit the active accent colour instead of relying on
 * font-specific Unicode coverage.
 */
public final class KapyIcons {
	private KapyIcons() {
	}

	public static void draw(GuiGraphics graphics, KapyCategory category, int x, int y, int size, int color) {
		int unit = Math.max(1, size / 12);
		switch (category) {
			case VISUALS -> drawSparkle(graphics, x, y, size, color, unit);
			case COMBAT -> drawCrosshair(graphics, x, y, size, color, unit);
			case DONUTSMP -> drawRing(graphics, x, y, size, color);
			case MISC -> drawSliders(graphics, x, y, size, color, unit);
			case BASEFINDING -> drawCompass(graphics, x, y, size, color, unit);
			case HUD -> drawScreen(graphics, x, y, size, color, unit);
		}
	}

	private static void drawSparkle(GuiGraphics graphics, int x, int y, int size, int color, int unit) {
		int centerX = x + size / 2;
		int centerY = y + size / 2;
		int arm = Math.max(2, size / 3);
		graphics.fill(centerX, centerY - arm, centerX + unit, centerY + arm + unit, color);
		graphics.fill(centerX - arm, centerY, centerX + arm + unit, centerY + unit, color);
		graphics.fill(centerX - arm / 2, centerY - arm / 2, centerX + unit, centerY + unit, color);
	}

	private static void drawCrosshair(GuiGraphics graphics, int x, int y, int size, int color, int unit) {
		int centerX = x + size / 2;
		int centerY = y + size / 2;
		int radius = Math.max(3, size / 2);
		graphics.fill(centerX - radius, centerY, centerX - 2, centerY + unit, color);
		graphics.fill(centerX + 2, centerY, centerX + radius + unit, centerY + unit, color);
		graphics.fill(centerX, centerY - radius, centerX + unit, centerY - 2, color);
		graphics.fill(centerX, centerY + 2, centerX + unit, centerY + radius + unit, color);
		graphics.fill(centerX, centerY, centerX + unit, centerY + unit, color);
	}

	private static void drawRing(GuiGraphics graphics, int x, int y, int size, int color) {
		float outer = Math.max(3.5F, size / 2.0F);
		float inner = outer * 0.52F;
		float center = size / 2.0F;
		// One horizontal span per row keeps this to `size` draw calls instead of
		// one per pixel.
		for (int py = 0; py < size; py++) {
			double dy = py + 0.5 - center;
			if (Math.abs(dy) > outer) {
				continue;
			}
			double outerHalf = Math.sqrt(Math.max(0.0, outer * outer - dy * dy));
			double innerHalf = Math.abs(dy) >= inner ? 0.0 : Math.sqrt(inner * inner - dy * dy);
			int leftOuter = (int) Math.round(center - outerHalf);
			int rightOuter = (int) Math.round(center + outerHalf);
			int leftInner = (int) Math.round(center - innerHalf);
			int rightInner = (int) Math.round(center + innerHalf);
			if (innerHalf <= 0.0) {
				graphics.fill(x + leftOuter, y + py, x + rightOuter, y + py + 1, color);
			} else {
				graphics.fill(x + leftOuter, y + py, x + leftInner, y + py + 1, color);
				graphics.fill(x + rightInner, y + py, x + rightOuter, y + py + 1, color);
			}
		}
	}

	private static void drawSliders(GuiGraphics graphics, int x, int y, int size, int color, int unit) {
		int left = x + 2;
		int width = Math.max(5, size - 4);
		for (int row = 0; row < 3; row++) {
			int rowY = y + 2 + row * Math.max(3, size / 3);
			graphics.fill(left, rowY, left + width, rowY + unit, withAlpha(color, 130));
			int knob = left + (row == 1 ? width / 3 : row == 2 ? width * 2 / 3 : width / 2);
			graphics.fill(knob, rowY - unit, knob + 2, rowY + unit * 2, color);
		}
	}

	private static void drawCompass(GuiGraphics graphics, int x, int y, int size, int color, int unit) {
		int centerX = x + size / 2;
		int centerY = y + size / 2;
		int radius = Math.max(3, size / 2 - 1);
		for (int row = -radius; row <= radius; row++) {
			int half = (int) Math.round(Math.sqrt(Math.max(0, radius * radius - row * row)));
			if (row == 0) {
				graphics.fill(centerX - half, centerY, centerX + half + unit, centerY + unit, color);
			} else if (Math.abs(row) == radius) {
				graphics.fill(centerX - half, centerY + row, centerX - half + unit, centerY + row + unit, color);
				graphics.fill(centerX + half, centerY + row, centerX + half + unit, centerY + row + unit, color);
			}
		}
		graphics.fill(centerX, centerY - radius + 1, centerX + unit, centerY + 1, color);
		graphics.fill(centerX, centerY - 1, centerX + radius / 2, centerY + unit, withAlpha(color, 180));
	}

	private static void drawScreen(GuiGraphics graphics, int x, int y, int size, int color, int unit) {
		int left = x + 1;
		int top = y + 2;
		int width = Math.max(5, size - 2);
		int height = Math.max(5, size - 4);
		graphics.fill(left, top, left + width, top + unit, color);
		graphics.fill(left, top + height, left + width, top + height + unit, color);
		graphics.fill(left, top, left + unit, top + height + unit, color);
		graphics.fill(left + width - unit, top, left + width, top + height + unit, color);
		graphics.fill(left + 2, top + 4, left + width - 2, top + 5, withAlpha(color, 180));
		graphics.fill(left + 2, top + 7, left + width - 4, top + 8, withAlpha(color, 120));
	}

	private static int withAlpha(int color, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
	}
}
