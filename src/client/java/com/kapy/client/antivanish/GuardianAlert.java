package com.kapy.client.antivanish;

import com.kapy.Kapy;
import com.kapy.client.gui.KapyTheme;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/**
 * Elder-guardian alert. A giant face slams up from below the screen, shakes the
 * frame, throws out shockwaves and glitches apart. The face is the configured
 * player's skin; the sound is the guardian curse.
 *
 * <p>The curse sound is three seconds long, so the whole sequence is three
 * seconds too: slam, shockwave, glitch, release. Nothing darkens the screen —
 * the alert sits on top of the world, with only thin edge glow to frame it.</p>
 */
public final class GuardianAlert {
	private static final long DURATION_MS = 3_000L;
	private static final long FADE_OUT_MS = 340L;
	private static final long GLITCH_PERIOD_MS = 620L;
	private static final long GLITCH_LENGTH_MS = 100L;
	private static final long GLITCH_START_MS = 520L;
	private static final long SLIDE_MS = 320L;

	private static boolean active;
	private static long startedAt;
	private static String faceName = "";
	private static String labelName = "";

	private GuardianAlert() {
	}

	public static boolean show(String label, String face, boolean withSound) {
		long now = System.currentTimeMillis();
		if (active && now - startedAt < DURATION_MS) {
			return false;
		}

		active = true;
		startedAt = now;
		faceName = face == null ? "" : face.trim();
		labelName = label == null ? "" : label.trim();

		if (withSound) {
			// One clean curse at normal pitch: the old second layer ran at 0.48
			// pitch, which stretched the sound past six seconds and threw the
			// animation out of sync.
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 0.95F));
		}
		return true;
	}

	public static void render(GuiGraphics graphics) {
		if (!active) {
			return;
		}

		try {
			renderFrame(graphics);
		} catch (RuntimeException exception) {
			active = false;
			Kapy.LOGGER.warn("Guardian alert rendering failed; stopping the animation", exception);
		}
	}

	private static void renderFrame(GuiGraphics graphics) {
		long now = System.currentTimeMillis();
		long elapsed = now - startedAt;
		if (elapsed >= DURATION_MS) {
			active = false;
			return;
		}

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		if (width <= 0 || height <= 0) {
			return;
		}

		float appear = smooth(clamp(elapsed / 70.0F));
		float leave = smooth(clamp((DURATION_MS - elapsed) / (float) FADE_OUT_MS));
		float alpha = Math.min(appear, leave);

		// Only the edges glow: no full-screen fill, so the world stays visible.
		int edge = Math.max(24, Math.min(width, height) / 10);
		int edgeColor = argb(alpha * 0.30F, 0x3A0006);
		graphics.fillGradient(0, 0, width, edge, edgeColor, 0x00000000);
		graphics.fillGradient(0, height - edge, width, height, 0x00000000, edgeColor);
		int sideColor = argb(alpha * 0.14F, 0x3A0006);
		graphics.fillGradient(0, 0, edge, height, sideColor, 0x00000000);
		graphics.fillGradient(width - edge, 0, width, height, 0x00000000, sideColor);

		// Two rings timed to the sound's opening hits.
		drawShockwave(graphics, width, height, elapsed, 0L, alpha);
		drawShockwave(graphics, width, height, elapsed, 420L, alpha);

		float slide = easeOutBack(clamp((elapsed - 40.0F) / (float) SLIDE_MS));
		float breathe = 1.0F + 0.02F * (float) Math.sin(elapsed * 0.0058);
		int size = (int) (Math.min(width, height) * 0.58F * breathe);

		float shake = 9.0F * (1.0F - clamp(elapsed / 420.0F));
		int shakeX = (int) (Math.sin(elapsed * 0.12) * shake);
		int shakeY = (int) (Math.cos(elapsed * 0.15) * shake * 0.6F);

		int centerX = width / 2 + shakeX;
		int endY = (height - size) / 2 - (int) (height * 0.015F);
		int startY = height + 26;
		int y = (int) (startY + (endY - startY) * slide) + shakeY;
		int x = centerX - size / 2;

		Identifier texture = SkinCache.get(faceName);
		if (texture == null) {
			texture = SkinCache.fallback();
		}

		// Soft drop shadow so the head separates from the world behind it.
		KapyTheme.roundedRect(graphics, x - 8, y - 8, size + 16, size + 16, 6, argb(alpha * 0.55F, 0x000000));

		boolean glitching = elapsed > GLITCH_START_MS && elapsed < DURATION_MS - 300L
				&& (elapsed - GLITCH_START_MS) % GLITCH_PERIOD_MS < GLITCH_LENGTH_MS;
		if (texture != null) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
			if (glitching) {
				drawGlitch(graphics, texture, x, y, size, elapsed);
			}
		} else {
			drawFallbackFace(graphics, x, y, size, alpha, elapsed);
		}

		// Frame and corner brackets.
		graphics.renderOutline(x - 3, y - 3, size + 6, size + 6, argb(alpha * 0.55F, 0xFF2A34));
		int bracket = argb(alpha * 0.95F, 0xFF5A64);
		drawBracket(graphics, x - 8, y - 8, 1, 1, 26, 2, bracket);
		drawBracket(graphics, x + size + 7, y - 8, -1, 1, 26, 2, bracket);
		drawBracket(graphics, x - 8, y + size + 7, 1, -1, 26, 2, bracket);
		drawBracket(graphics, x + size + 7, y + size + 7, -1, -1, 26, 2, bracket);

		drawTitle(graphics, width, height, endY, size, elapsed, alpha);
	}

	private static void drawTitle(GuiGraphics graphics, int width, int height, int endY, int size, long elapsed,
			float alpha) {
		Font font = Minecraft.getInstance().font;
		int titleY = endY - 26;
		if (titleY < 12) {
			titleY = 12;
		}

		// The type-on runs with the first hit of the curse, then holds.
		String title = "VANISH DETECTED";
		int reveal = (int) (title.length() * clamp((elapsed - 90.0F) / 240.0F));
		if (reveal > 0) {
			String visible = title.substring(0, Math.min(title.length(), reveal));
			trackedCentered(graphics, font, visible, width / 2, titleY, 3,
					argb(alpha * 0.96F, 0xFF4A52));
		}

		// A hairline that grows out from the middle under the title.
		float lineReveal = clamp((elapsed - 230.0F) / 300.0F);
		int lineWidth = (int) (width * 0.34F * lineReveal);
		if (lineWidth > 2) {
			int lineY = titleY + 12;
			graphics.fill(width / 2 - lineWidth / 2, lineY, width / 2 + lineWidth / 2, lineY + 1,
					argb(alpha * 0.75F, 0x8A0F14));
		}

		float labelAlpha = clamp((elapsed - 300.0F) / 150.0F);
		String label = labelName.isEmpty() ? faceName : labelName;
		if (!label.isEmpty() && labelAlpha > 0.0F) {
			int nameY = endY + size + 10;
			if (nameY > height - 26) {
				nameY = height - 26;
			}
			int nameWidth = font.width(label);
			graphics.drawString(font, label, (width - nameWidth) / 2, nameY,
					argb(alpha * labelAlpha, 0xFFFFFF), true);
		}

		if (height > 40) {
			trackedCentered(graphics, font, "ANTI-VANISH", width / 2, height - 18, 2,
					argb(alpha * 0.55F, 0x8A6A72));
		}
	}

	private static void drawGlitch(GuiGraphics graphics, Identifier texture, int x, int y, int size, long elapsed) {
		int bands = 4;
		int bandHeight = Math.max(3, size / 12);

		for (int band = 0; band < bands; band++) {
			int seed = (int) ((elapsed / 37L + band * 91L) % 17L);
			int bandY = y + band * size / bands;
			int shift = (seed - 8) * 2;
			int tint = (band % 2 == 0) ? 0xA0FF2A3A : 0xA02AD8FF;

			float vOffset = 8.0F * (bandY - y) / size;
			float vHeight = 8.0F * bandHeight / size;
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + shift, bandY,
					8.0F, 8.0F + vOffset, size, bandHeight, 8, Math.max(1, (int) vHeight), 64, 64, tint);
		}
	}

	/**
	 * Used when a skin cannot be resolved, so the alert always has a face.
	 */
	private static void drawFallbackFace(GuiGraphics graphics, int x, int y, int size, float alpha, long elapsed) {
		KapyTheme.roundedRect(graphics, x, y, size, size, 5, argb(alpha, 0x0C171B));

		int eyeSize = Math.max(4, size / 7);
		int eyeY = y + (int) (size * 0.36F);
		int glow = (int) (alpha * (170.0F + 70.0F * (float) Math.sin(elapsed * 0.01)));
		int eyeColor = argb(Math.min(1.0F, glow / 255.0F), 0x7CF7FF);

		graphics.fill(x + (int) (size * 0.22F), eyeY, x + (int) (size * 0.22F) + eyeSize, eyeY + eyeSize, eyeColor);
		graphics.fill(x + (int) (size * 0.60F), eyeY, x + (int) (size * 0.60F) + eyeSize, eyeY + eyeSize, eyeColor);

		int mouthY = y + (int) (size * 0.62F);
		int mouthWidth = (int) (size * 0.46F);
		graphics.fill(x + (size - mouthWidth) / 2, mouthY, x + (size + mouthWidth) / 2, mouthY + 2,
				argb(alpha * 0.7F, 0x7CF7FF));

		for (int i = 0; i < 4; i++) {
			int toothX = x + (size - mouthWidth) / 2 + i * mouthWidth / 4;
			graphics.fill(toothX, mouthY, toothX + 1, mouthY + Math.max(4, size / 22), argb(alpha * 0.5F, 0x7CF7FF));
		}
	}

	private static void drawShockwave(GuiGraphics graphics, int width, int height, long elapsed, long delay,
			float alpha) {
		float life = (elapsed - delay) / 800.0F;
		if (life <= 0.0F || life >= 1.0F) {
			return;
		}

		float radius = Math.min(width, height) * (0.10F + 0.74F * easeOut(life));
		int centerX = width / 2;
		int centerY = height / 2;
		int color = argb((1.0F - life) * alpha * 0.6F, 0xFF3040);
		int thickness = Math.max(1, (int) (4.0F * (1.0F - life)) + 1);

		for (int ring = 0; ring < thickness; ring++) {
			int diameter = (int) (radius * 2.0F) - ring * 2;
			if (diameter < 4) {
				return;
			}
			graphics.renderOutline(centerX - (int) radius + ring, centerY - (int) radius + ring,
					diameter, diameter, color);
		}
	}

	private static void drawBracket(GuiGraphics graphics, int x, int y, int dx, int dy, int arm, int thickness,
			int color) {
		int horizontalStart = Math.min(x, x + dx * arm);
		int horizontalEnd = Math.max(x, x + dx * arm);
		int horizontalY = dy > 0 ? y : y - thickness + 1;
		graphics.fill(horizontalStart, horizontalY, horizontalEnd, horizontalY + thickness, color);

		int verticalStart = Math.min(y, y + dy * arm);
		int verticalEnd = Math.max(y, y + dy * arm);
		int verticalX = dx > 0 ? x : x - thickness + 1;
		graphics.fill(verticalX, verticalStart, verticalX + thickness, verticalEnd, color);
	}

	private static void trackedCentered(GuiGraphics graphics, Font font, String text, int centerX, int y,
			int spacing, int color) {
		if (text.isEmpty()) {
			return;
		}

		int total = 0;
		for (int i = 0; i < text.length(); i++) {
			total += font.width(String.valueOf(text.charAt(i))) + spacing;
		}
		total -= spacing;

		int x = centerX - total / 2;
		for (int i = 0; i < text.length(); i++) {
			String character = String.valueOf(text.charAt(i));
			graphics.drawString(font, character, x, y, color, true);
			x += font.width(character) + spacing;
		}
	}

	public static boolean isActive() {
		return active;
	}

	private static int argb(float alpha, int rgb) {
		int clamped = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
		return (clamped << 24) | (rgb & 0xFFFFFF);
	}

	private static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static float smooth(float value) {
		float t = clamp(value);
		return t * t * (3.0F - 2.0F * t);
	}

	private static float easeOut(float value) {
		float inverse = 1.0F - clamp(value);
		return 1.0F - inverse * inverse * inverse;
	}

	private static float easeOutBack(float value) {
		float t = clamp(value) - 1.0F;
		float overshoot = 1.70158F;
		return 1.0F + (overshoot + 1.0F) * t * t * t + overshoot * t * t;
	}
}
