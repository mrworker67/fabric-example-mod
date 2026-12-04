package com.kapy.client.antivanish;

import com.kapy.Kapy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/**
 * Elder-guardian style alert: a large head slides down over the screen with the
 * curse sound, then fades away. The face texture is the configured player skin.
 */
public final class GuardianAlert {
	private static final long DURATION_MS = 3_600L;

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
			Minecraft.getInstance().getSoundManager().play(
					SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F));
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
		float progress = (now - startedAt) / (float) DURATION_MS;
		if (progress >= 1.0F) {
			active = false;
			return;
		}

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float fadeIn = clamp(progress / 0.12F);
		float fadeOut = clamp((1.0F - progress) / 0.30F);
		float alpha = Math.min(fadeIn, fadeOut);

		int wash = ((int) (alpha * 0.78F * 255.0F)) << 24;
		graphics.fill(0, 0, width, height, wash);

		int vignette = ((int) (alpha * 0.45F * 255.0F) << 24) | 0x3C0000;
		graphics.fillGradient(0, 0, width, height / 3, vignette, 0x00000000);
		graphics.fillGradient(0, height - height / 3, width, height, 0x00000000, vignette);

		float slide = easeOut(clamp(progress / 0.55F));
		int size = (int) (Math.min(width, height) * 0.60F);
		int x = (width - size) / 2;
		int endY = (height - size) / 2;
		int startY = -size;
		int y = (int) (startY + (endY - startY) * slide);

		Identifier texture = SkinCache.get(faceName);
		if (texture == null) {
			texture = SkinCache.fallback();
		}

		if (texture != null) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y,
					8.0F, 8.0F, size, size, 8, 8, 64, 64);
			graphics.renderOutline(x - 2, y - 2, size + 4, size + 4,
					((int) (alpha * 0.55F * 255.0F) << 24) | 0xFFFFFF);
		}

		// The black cover fades the head in and out without needing a shader tint.
		int cover = ((int) ((1.0F - alpha) * 255.0F)) << 24;
		graphics.fill(x, y, x + size, y + size, cover);

		String label = labelName.isEmpty() ? faceName : labelName;
		if (!label.isEmpty()) {
			Font font = Minecraft.getInstance().font;
			int textWidth = font.width(label);
			int color = ((int) (alpha * 255.0F) << 24) | 0xFFFFFF;
			graphics.drawString(font, label, (width - textWidth) / 2, endY + size + 10, color, true);
		}
	}

	public static boolean isActive() {
		return active;
	}

	private static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static float easeOut(float value) {
		float inverse = 1.0F - value;
		return 1.0F - inverse * inverse * inverse;
	}
}
