package com.kapy.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Procedural vector icon set.
 *
 * <p>Every glyph is drawn from primitives (lines, circles, rings, polygons)
 * instead of font characters or stretched rectangles, so it stays crisp at any
 * size and inherits the caller's accent colour. Categories, individual
 * modules and the Kapy brand mark all live here.</p>
 */
public final class KapyIcons {
	private KapyIcons() {
	}

	// ---------------------------------------------------------------------
	// Public glyphs
	// ---------------------------------------------------------------------

	public static void draw(GuiGraphics graphics, KapyCategory category, int x, int y, int size, int color) {
		float s = size;
		float cx = x + s / 2.0F;
		float cy = y + s / 2.0F;
		float hair = Math.max(1.0F, s * 0.055F);
		switch (category) {
			case VISUALS -> {
				star(graphics, cx - s * 0.08F, cy - s * 0.06F, s * 0.38F, s * 0.10F, 4, 0.0F, color);
				star(graphics, cx + s * 0.28F, cy + s * 0.26F, s * 0.15F, s * 0.04F, 4, 0.0F,
						withAlpha(color, 150));
			}
			case COMBAT -> {
				ring(graphics, cx, cy, s * 0.34F, hair, color);
				line(graphics, cx - s * 0.47F, cy, cx - s * 0.27F, cy, hair, color);
				line(graphics, cx + s * 0.27F, cy, cx + s * 0.47F, cy, hair, color);
				line(graphics, cx, cy - s * 0.47F, cx, cy - s * 0.27F, hair, color);
				line(graphics, cx, cy + s * 0.27F, cx, cy + s * 0.47F, hair, color);
				circle(graphics, cx, cy, s * 0.06F, color);
			}
			case DONUTSMP -> {
				ring(graphics, cx, cy, s * 0.33F, s * 0.17F, color);
				float sprinkle = Math.max(1.0F, s * 0.07F);
				circle(graphics, cx + s * 0.12F, cy - s * 0.28F, sprinkle, withAlpha(color, 130));
				circle(graphics, cx - s * 0.25F, cy + s * 0.13F, sprinkle, withAlpha(color, 170));
				circle(graphics, cx + s * 0.22F, cy + s * 0.22F, sprinkle, withAlpha(color, 110));
			}
			case MISC -> {
				for (int row = -1; row <= 1; row++) {
					float rowY = cy + row * s * 0.22F;
					fill(graphics, x + s * 0.15F, rowY, s * 0.70F, Math.max(1.0F, s * 0.045F),
							withAlpha(color, 120));
					float knob = x + s * (row == -1 ? 0.38F : row == 0 ? 0.63F : 0.47F);
					circle(graphics, knob, rowY + s * 0.02F, s * 0.085F, color);
				}
			}
			case BASEFINDING -> {
				ring(graphics, cx, cy, s * 0.38F, hair, withAlpha(color, 90));
				ring(graphics, cx, cy, s * 0.19F, hair, withAlpha(color, 130));
				line(graphics, cx, cy, cx + s * 0.24F, cy - s * 0.24F, hair, color);
				circle(graphics, cx + s * 0.22F, cy - s * 0.10F, s * 0.055F, color);
				circle(graphics, cx, cy, s * 0.045F, color);
			}
			case HUD -> {
				strokeRect(graphics, x + s * 0.10F, y + s * 0.20F, s * 0.62F, s * 0.44F, hair, color);
				strokeRect(graphics, x + s * 0.34F, y + s * 0.40F, s * 0.56F, s * 0.42F, hair,
						withAlpha(color, 160));
				line(graphics, x + s * 0.18F, y + s * 0.32F, x + s * 0.44F, y + s * 0.32F, hair, color);
				line(graphics, x + s * 0.42F, y + s * 0.53F, x + s * 0.80F, y + s * 0.53F, hair,
						withAlpha(color, 170));
			}
		}
	}

	/**
	 * A unique glyph per module. Unknown ids fall back to the category icon.
	 */
	public static void drawModule(GuiGraphics graphics, String moduleId, int x, int y, int size, int color) {
		float s = size;
		float cx = x + s / 2.0F;
		float cy = y + s / 2.0F;
		float hair = Math.max(1.0F, s * 0.06F);
		float dim = s * 0.10F;
		switch (moduleId) {
			case "custom_sky" -> {
				for (float angle = 40.0F; angle <= 320.0F; angle += 9.0F) {
					double rad = Math.toRadians(angle);
					circle(graphics, cx - s * 0.04F + (float) Math.cos(rad) * s * 0.20F,
							cy + s * 0.02F + (float) Math.sin(rad) * s * 0.20F, s * 0.13F, color);
				}
				star(graphics, cx + s * 0.27F, cy - s * 0.25F, s * 0.16F, s * 0.04F, 4, 0.0F,
						withAlpha(color, 200));
			}
			case "custom_glint" -> {
				star(graphics, cx - s * 0.05F, cy + s * 0.03F, s * 0.40F, s * 0.09F, 4, 0.0F, color);
				star(graphics, cx + s * 0.30F, cy - s * 0.26F, s * 0.14F, s * 0.03F, 4, 0.0F,
						withAlpha(color, 180));
				star(graphics, cx + s * 0.24F, cy + s * 0.32F, s * 0.10F, s * 0.02F, 4, 0.0F,
						withAlpha(color, 130));
			}
			case "cosmetic" -> {
				ring(graphics, cx, cy + s * 0.10F, s * 0.32F, hair, withAlpha(color, 110));
				diamondShape(graphics, cx, cy - s * 0.08F, s * 0.20F, s * 0.26F, color);
				circle(graphics, cx + s * 0.30F, cy + s * 0.06F, s * 0.06F, withAlpha(color, 200));
				circle(graphics, cx - s * 0.30F, cy + s * 0.16F, s * 0.045F, withAlpha(color, 150));
			}
			case "item_physics" -> {
				float top = cy - s * 0.30F;
				float mid = cy - s * 0.02F;
				float bottom = cy + s * 0.30F;
				float halfW = s * 0.28F;
				polygon(graphics,
						new float[]{cx, cx + halfW, cx, cx - halfW},
						new float[]{top, mid, mid + s * 0.10F, mid},
						withAlpha(color, 220));
				polygon(graphics,
						new float[]{cx - halfW, cx, cx, cx - halfW},
						new float[]{mid, mid + s * 0.10F, bottom, bottom - s * 0.10F},
						withAlpha(color, 120));
				polygon(graphics,
						new float[]{cx + halfW, cx, cx, cx + halfW},
						new float[]{mid, mid + s * 0.10F, bottom, bottom - s * 0.10F},
						withAlpha(color, 170));
				line(graphics, cx, mid + s * 0.10F, cx, bottom, hair, color);
			}
			case "fullbright" -> {
				circle(graphics, cx, cy, s * 0.20F, color);
				for (int ray = 0; ray < 8; ray++) {
					double angle = ray * Math.PI / 4.0;
					float cos = (float) Math.cos(angle);
					float sin = (float) Math.sin(angle);
					line(graphics, cx + cos * s * 0.31F, cy + sin * s * 0.31F,
							cx + cos * s * 0.44F, cy + sin * s * 0.44F, hair, color);
				}
			}
			case "block_outline" -> {
				float halfW = s * 0.30F;
				float topY = cy - s * 0.30F;
				float midY = cy - s * 0.08F;
				float bottomY = cy + s * 0.30F;
				line(graphics, cx, topY, cx + halfW, midY, hair, color);
				line(graphics, cx, topY, cx - halfW, midY, hair, color);
				line(graphics, cx + halfW, midY, cx + halfW, bottomY - s * 0.10F, hair,
						withAlpha(color, 160));
				line(graphics, cx - halfW, midY, cx - halfW, bottomY - s * 0.10F, hair,
						withAlpha(color, 160));
				line(graphics, cx, midY + s * 0.10F, cx, bottomY, hair, color);
				line(graphics, cx + halfW, bottomY - s * 0.10F, cx, bottomY, hair, withAlpha(color, 160));
				line(graphics, cx - halfW, bottomY - s * 0.10F, cx, bottomY, hair, withAlpha(color, 160));
				line(graphics, cx, midY + s * 0.10F, cx - halfW, midY, hair, withAlpha(color, 120));
				line(graphics, cx, midY + s * 0.10F, cx + halfW, midY, hair, withAlpha(color, 120));
			}
			case "zoom" -> {
				ring(graphics, cx - s * 0.08F, cy - s * 0.08F, s * 0.25F, hair, color);
				line(graphics, cx + s * 0.10F, cy + s * 0.10F, cx + s * 0.34F, cy + s * 0.34F,
						Math.max(1.5F, s * 0.09F), color);
				line(graphics, cx - s * 0.08F, cy - s * 0.18F, cx - s * 0.08F, cy + s * 0.02F, hair,
						withAlpha(color, 160));
				line(graphics, cx - s * 0.18F, cy - s * 0.08F, cx + s * 0.02F, cy - s * 0.08F, hair,
						withAlpha(color, 160));
			}
			case "viewmodel" -> {
				fill(graphics, cx - s * 0.05F, cy - s * 0.02F, s * 0.24F, s * 0.36F, color);
				circle(graphics, cx + s * 0.07F, cy - s * 0.04F, s * 0.10F, color);
				for (int finger = 0; finger < 4; finger++) {
					float fingerX = cx - s * 0.22F + finger * s * 0.085F;
					fill(graphics, fingerX, cy - s * 0.30F + finger * s * 0.012F, s * 0.06F,
							s * 0.22F - finger * s * 0.02F, withAlpha(color, 220 - finger * 30));
				}
				fill(graphics, cx - s * 0.26F, cy + s * 0.06F, s * 0.10F, s * 0.18F,
						withAlpha(color, 170));
			}
			case "freelook" -> {
				polygon(graphics, eyeX(cx, s, true), eyeY(cy, s, true), withAlpha(color, 230));
				circle(graphics, cx, cy, s * 0.13F, color);
				circle(graphics, cx, cy, s * 0.055F, withAlpha(0x000000, 150));
			}
			case "storage_esp" -> {
				roundedSquare(graphics, cx - s * 0.32F, cy - s * 0.18F, s * 0.64F, s * 0.42F, s * 0.07F,
						withAlpha(color, 200));
				line(graphics, cx - s * 0.32F, cy - s * 0.04F, cx + s * 0.32F, cy - s * 0.04F, hair, color);
				fill(graphics, cx - s * 0.06F, cy - s * 0.04F, s * 0.12F, s * 0.12F, color);
				roundedSquare(graphics, cx - s * 0.36F, cy + s * 0.24F, s * 0.10F, s * 0.07F, s * 0.02F,
						withAlpha(color, 150));
				roundedSquare(graphics, cx + s * 0.26F, cy + s * 0.24F, s * 0.10F, s * 0.07F, s * 0.02F,
						withAlpha(color, 150));
			}
			case "player_esp" -> {
				circle(graphics, cx, cy - s * 0.17F, s * 0.13F, color);
				polygon(graphics,
						new float[]{cx - s * 0.27F, cx - s * 0.16F, cx, cx + s * 0.16F, cx + s * 0.27F},
						new float[]{cy + s * 0.32F, cy + s * 0.08F, cy + s * 0.01F, cy + s * 0.08F,
								cy + s * 0.32F},
						withAlpha(color, 190));
			}
			case "anti_vanish" -> {
				for (float angle = 180.0F; angle <= 360.0F; angle += 8.0F) {
					double rad = Math.toRadians(angle);
					circle(graphics, cx + (float) Math.cos(rad) * s * 0.24F,
							cy - s * 0.02F + (float) Math.sin(rad) * s * 0.24F, s * 0.05F, color);
				}
				line(graphics, cx - s * 0.24F, cy - s * 0.02F, cx - s * 0.24F, cy + s * 0.22F, hair, color);
				line(graphics, cx + s * 0.24F, cy - s * 0.02F, cx + s * 0.24F, cy + s * 0.22F, hair, color);
				float step = s * 0.12F;
				for (int i = 0; i < 4; i++) {
					float x0 = cx - s * 0.24F + i * step;
					float x1 = x0 + step;
					float y0 = i % 2 == 0 ? cy + s * 0.22F : cy + s * 0.13F;
					float y1 = i % 2 == 0 ? cy + s * 0.13F : cy + s * 0.22F;
					line(graphics, x0, y0, x1, y1, hair, color);
				}
				circle(graphics, cx - s * 0.09F, cy - s * 0.02F, s * 0.045F, color);
				circle(graphics, cx + s * 0.09F, cy - s * 0.02F, s * 0.045F, color);
			}
			case "staff_list" -> {
				float[] shieldX = {cx - s * 0.26F, cx + s * 0.26F, cx + s * 0.26F, cx, cx - s * 0.26F};
				float[] shieldY = {cy - s * 0.30F, cy - s * 0.30F, cy + s * 0.06F, cy + s * 0.34F,
						cy + s * 0.06F};
				polygon(graphics, shieldX, shieldY, withAlpha(color, 200));
				star(graphics, cx, cy - s * 0.04F, s * 0.14F, s * 0.05F, 4, 0.0F, withAlpha(0x000000, 170));
			}
			case "sus_chunk_finder" -> {
				ring(graphics, cx, cy, s * 0.36F, hair, withAlpha(color, 100));
				ring(graphics, cx, cy, s * 0.18F, hair, withAlpha(color, 140));
				line(graphics, cx, cy, cx + s * 0.25F, cy - s * 0.25F, hair, color);
				circle(graphics, cx + s * 0.20F, cy - s * 0.08F, s * 0.06F, color);
				circle(graphics, cx - s * 0.14F, cy + s * 0.19F, s * 0.045F, withAlpha(color, 160));
				circle(graphics, cx, cy, s * 0.04F, color);
			}
			case "cps" -> {
				roundedSquare(graphics, cx - s * 0.20F, cy - s * 0.28F, s * 0.40F, s * 0.56F, s * 0.14F,
						withAlpha(color, 220));
				line(graphics, cx, cy - s * 0.26F, cx, cy, hair, withAlpha(0x000000, 160));
				fill(graphics, cx - s * 0.04F, cy - s * 0.18F, s * 0.08F, s * 0.16F,
						withAlpha(0x000000, 160));
				circle(graphics, cx, cy + s * 0.18F, s * 0.05F, withAlpha(0x000000, 130));
			}
			case "fps" -> {
				for (float angle = 180.0F; angle <= 360.0F; angle += 8.0F) {
					double rad = Math.toRadians(angle);
					circle(graphics, cx + (float) Math.cos(rad) * s * 0.28F,
							cy + s * 0.08F + (float) Math.sin(rad) * s * 0.28F, s * 0.045F,
							withAlpha(color, 170));
				}
				line(graphics, cx, cy + s * 0.08F, cx + s * 0.16F, cy - s * 0.16F,
						Math.max(1.0F, s * 0.07F), color);
				circle(graphics, cx, cy + s * 0.08F, s * 0.06F, color);
			}
			case "ping" -> {
				for (int bar = 0; bar < 4; bar++) {
					float barHeight = s * (0.14F + bar * 0.10F);
					fill(graphics, cx - s * 0.30F + bar * s * 0.17F, cy + s * 0.28F - barHeight,
							s * 0.10F, barHeight, bar == 3 ? color : withAlpha(color, 110 + bar * 40));
				}
			}
			case "coordinates" -> {
				ring(graphics, cx, cy - s * 0.10F, s * 0.20F, hair, color);
				line(graphics, cx - s * 0.14F, cy + s * 0.04F, cx, cy + s * 0.32F, hair, color);
				line(graphics, cx + s * 0.14F, cy + s * 0.04F, cx, cy + s * 0.32F, hair, color);
				circle(graphics, cx, cy - s * 0.10F, s * 0.06F, color);
			}
			case "keystrokes" -> {
				strokeRect(graphics, cx - s * 0.34F, cy - s * 0.22F, s * 0.68F, s * 0.44F, hair,
						withAlpha(color, 220));
				for (int row = 0; row < 2; row++) {
					for (int key = 0; key < 3; key++) {
						fill(graphics, cx - s * 0.24F + key * s * 0.18F, cy - s * 0.12F + row * s * 0.14F,
								s * 0.10F, s * 0.08F, withAlpha(color, row == 0 ? 200 : 140));
					}
				}
				fill(graphics, cx - s * 0.16F, cy + s * 0.08F, s * 0.32F, s * 0.06F,
						withAlpha(color, 170));
			}
			default -> draw(graphics, KapyCategory.VISUALS, x, y, size, color);
		}
	}

	/**
	 * The Kapy mark: a rounded accent tile with a geometric K cut out of it.
	 */
	public static void drawBrand(GuiGraphics graphics, int x, int y, int size, int accent) {
		float s = size;
		KapyTheme.roundedGradient(graphics, x, y, size, size, Math.max(3, Math.round(s * 0.28F)),
				accent, KapyTheme.blend(accent, 0xFF8A5DFF, 0.45F));
		int ink = 0xFF0A0B10;
		float thickness = Math.max(1.5F, s * 0.11F);
		float left = x + s * 0.30F;
		float top = y + s * 0.22F;
		float bottom = y + s * 0.78F;
		line(graphics, left, top, left, bottom, thickness, ink);
		line(graphics, left, y + s * 0.50F, x + s * 0.70F, top, thickness, ink);
		line(graphics, left, y + s * 0.50F, x + s * 0.70F, bottom, thickness, ink);
	}

	// ---------------------------------------------------------------------
	// Primitives (public so the ClickGUI can share them)
	// ---------------------------------------------------------------------

	public static void fill(GuiGraphics graphics, float x, float y, float width, float height, int color) {
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + width);
		int y1 = Math.round(y + height);
		if (x1 > x0 && y1 > y0) {
			graphics.fill(x0, y0, x1, y1, color);
		}
	}

	public static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float thickness,
			int color) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		int steps = Math.max(1, Math.round(length * 2.0F));
		float half = Math.max(0.5F, thickness * 0.5F);
		for (int step = 0; step <= steps; step++) {
			float t = step / (float) steps;
			fill(graphics, x0 + dx * t - half, y0 + dy * t - half, thickness, thickness, color);
		}
	}

	public static void circle(GuiGraphics graphics, float cx, float cy, float radius, int color) {
		if (radius <= 0.0F) {
			return;
		}
		int top = (int) Math.floor(cy - radius);
		int bottom = (int) Math.ceil(cy + radius);
		for (int py = top; py < bottom; py++) {
			float dy = py + 0.5F - cy;
			float outside = radius * radius - dy * dy;
			if (outside <= 0.0F) {
				continue;
			}
			float half = (float) Math.sqrt(outside);
			fill(graphics, cx - half, py, half * 2.0F, 1.0F, color);
		}
	}

	public static void ring(GuiGraphics graphics, float cx, float cy, float radius, float thickness, int color) {
		float inner = Math.max(0.0F, radius - Math.max(0.5F, thickness));
		int top = (int) Math.floor(cy - radius);
		int bottom = (int) Math.ceil(cy + radius);
		for (int py = top; py < bottom; py++) {
			float dy = py + 0.5F - cy;
			float outerSq = radius * radius - dy * dy;
			if (outerSq <= 0.0F) {
				continue;
			}
			float outerHalf = (float) Math.sqrt(outerSq);
			float innerSq = inner * inner - dy * dy;
			if (innerSq <= 0.0F) {
				fill(graphics, cx - outerHalf, py, outerHalf * 2.0F, 1.0F, color);
			} else {
				float innerHalf = (float) Math.sqrt(innerSq);
				fill(graphics, cx - outerHalf, py, outerHalf - innerHalf, 1.0F, color);
				fill(graphics, cx + innerHalf, py, outerHalf - innerHalf, 1.0F, color);
			}
		}
	}

	public static void polygon(GuiGraphics graphics, float[] xs, float[] ys, int color) {
		int count = Math.min(xs.length, ys.length);
		if (count < 3) {
			return;
		}
		float minY = Float.MAX_VALUE;
		float maxY = -Float.MAX_VALUE;
		for (int i = 0; i < count; i++) {
			minY = Math.min(minY, ys[i]);
			maxY = Math.max(maxY, ys[i]);
		}

		float[] crossings = new float[count];
		int top = (int) Math.floor(minY);
		int bottom = (int) Math.ceil(maxY);
		for (int py = top; py < bottom; py++) {
			float scanY = py + 0.5F;
			int crossingCount = 0;
			for (int i = 0; i < count; i++) {
				int j = (i + 1) % count;
				if ((ys[i] <= scanY && ys[j] > scanY) || (ys[j] <= scanY && ys[i] > scanY)) {
					crossings[crossingCount++] = xs[i]
							+ (scanY - ys[i]) / (ys[j] - ys[i]) * (xs[j] - xs[i]);
				}
			}
			for (int i = 1; i < crossingCount; i++) {
				float value = crossings[i];
				int j = i - 1;
				while (j >= 0 && crossings[j] > value) {
					crossings[j + 1] = crossings[j];
					j--;
				}
				crossings[j + 1] = value;
			}
			for (int i = 0; i + 1 < crossingCount; i += 2) {
				fill(graphics, crossings[i], py, crossings[i + 1] - crossings[i], 1.0F, color);
			}
		}
	}

	public static void star(GuiGraphics graphics, float cx, float cy, float outer, float inner, int points,
			float rotation, int color) {
		int vertices = points * 2;
		float[] xs = new float[vertices];
		float[] ys = new float[vertices];
		for (int i = 0; i < vertices; i++) {
			float radius = i % 2 == 0 ? outer : inner;
			float angle = rotation + (float) (Math.PI * i / points);
			xs[i] = cx + (float) Math.cos(angle) * radius;
			ys[i] = cy + (float) Math.sin(angle) * radius;
		}
		polygon(graphics, xs, ys, color);
	}

	public static void diamondShape(GuiGraphics graphics, float cx, float cy, float halfWidth, float halfHeight,
			int color) {
		polygon(graphics,
				new float[]{cx, cx + halfWidth, cx, cx - halfWidth},
				new float[]{cy - halfHeight, cy, cy + halfHeight, cy},
				color);
	}

	public static void strokeRect(GuiGraphics graphics, float x, float y, float width, float height,
			float thickness, int color) {
		fill(graphics, x, y, width, thickness, color);
		fill(graphics, x, y + height - thickness, width, thickness, color);
		fill(graphics, x, y, thickness, height, color);
		fill(graphics, x + width - thickness, y, thickness, height, color);
	}

	public static void roundedSquare(GuiGraphics graphics, float x, float y, float width, float height,
			float radius, int color) {
		int r = Math.max(0, Math.round(radius));
		int w = Math.round(width);
		int h = Math.round(height);
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		if (w <= 0 || h <= 0) {
			return;
		}
		r = Math.min(r, Math.min(w, h) / 2);
		for (int row = 0; row < h; row++) {
			int inset = 0;
			if (row < r) {
				double dy = r - row - 0.5;
				inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
			} else if (row >= h - r) {
				double dy = row + 0.5 - (h - r);
				inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
			}
			graphics.fill(x0 + inset, y0 + row, x0 + w - inset, y0 + row + 1, color);
		}
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private static int withAlpha(int color, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
	}

	/** Almond outline of an eye, clockwise from the left corner. */
	private static float[] eyeX(float cx, float s, boolean unused) {
		int segments = 14;
		float[] xs = new float[segments * 2 + 2];
		for (int i = 0; i <= segments; i++) {
			float t = i / (float) segments;
			xs[i] = cx - s * 0.34F + t * s * 0.68F;
		}
		for (int i = segments; i >= 0; i--) {
			xs[segments + 1 + (segments - i)] = xs[i];
		}
		xs[xs.length - 1] = xs[0];
		return xs;
	}

	private static float[] eyeY(float cy, float s, boolean unused) {
		int segments = 14;
		float[] ys = new float[segments * 2 + 2];
		for (int i = 0; i <= segments; i++) {
			float t = i / (float) segments;
			ys[i] = cy - (float) Math.sin(t * Math.PI) * s * 0.17F;
		}
		for (int i = segments; i >= 0; i--) {
			float t = i / (float) segments;
			ys[segments + 1 + (segments - i)] = cy + (float) Math.sin(t * Math.PI) * s * 0.17F;
		}
		ys[ys.length - 1] = ys[0];
		return ys;
	}
}
