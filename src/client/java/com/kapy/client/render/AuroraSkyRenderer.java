package com.kapy.client.render;

import com.kapy.Kapy;
import com.kapy.client.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;

/**
 * Draws a layered camera-relative aurora: a bright, flowing canopy overhead
 * plus tall close curtains. The geometry is submitted with the normal entity
 * pass, so terrain still occludes it naturally.
 */
public final class AuroraSkyRenderer {
	private static final int CURTAIN_BANDS = 6;
	private static final int CURTAIN_SEGMENTS = 28;
	private static final int CANOPY_RINGS = 12;
	private static final int CANOPY_SEGMENTS = 48;
	private static final double TAU = Math.PI * 2.0;

	/** Set when the aurora fails once, so a broken frame can never crash the client. */
	private static volatile boolean disabled;

	private AuroraSkyRenderer() {
	}

	public static void render(WorldRenderContext context) {
		if (disabled || !Modules.CUSTOM_SKY.auroraActive()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}

		SkyRenderState sky = context.worldState().skyRenderState;
		if (sky == null || sky.skybox != DimensionType.Skybox.OVERWORLD) {
			return;
		}

		// The vanilla sky is hidden underwater and inside fog volumes; do the same.
		if (minecraft.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE) {
			return;
		}

		PoseStack matrices = context.matrices();
		if (matrices == null) {
			return;
		}

		double time = System.nanoTime() / 1_000_000_000.0;
		// Clouds wash the aurora out while it rains, without changing the fog.
		float intensity = Modules.CUSTOM_SKY.auroraIntensity() * (1.0F - sky.rainBrightness * 0.8F);
		if (intensity <= 0.01F) {
			return;
		}

		// Keep the whole dome inside the far plane even on short render distances.
		double viewDistance = minecraft.options.renderDistance().get() * 16.0;
		double radius = Math.max(58.0, Math.min(142.0, viewDistance * 0.95));
		float canopyHeight = (float) Math.max(70.0, Math.min(128.0, radius * 0.92));

		var queue = context.commandQueue();
		if (queue == null) {
			return;
		}

		// Custom world geometry runs on the render thread: a failure here would take
		// the whole client down, so degrade to the vanilla sky instead.
		try {
			queue.submitCustomGeometry(matrices, RenderTypes.dragonRays(),
					(pose, vertices) -> {
						try {
							drawCanopy(pose, vertices, time, intensity, radius, canopyHeight);
							drawCurtains(pose, vertices, time, intensity, radius);
						} catch (RuntimeException exception) {
							disable(exception);
						}
					});
		} catch (RuntimeException exception) {
			disable(exception);
		}
	}

	private static void disable(RuntimeException exception) {
		if (!disabled) {
			disabled = true;
			Kapy.LOGGER.warn("Aurora rendering failed; falling back to the normal sky", exception);
		}
	}

	/**
	 * A dome of moving, saturated ribbons directly above the player. This is the
	 * layer that makes the aurora read as a sky-filling phenomenon instead of a
	 * thin band near the horizon.
	 */
	private static void drawCanopy(PoseStack.Pose pose, VertexConsumer vertices, double time, float intensity,
			double radius, float height) {
		float alphaScale = intensity * 0.78F;

		for (int ring = 0; ring < CANOPY_RINGS; ring++) {
			double rn0 = ring / (double) CANOPY_RINGS;
			double rn1 = (ring + 1) / (double) CANOPY_RINGS;

			for (int segment = 0; segment < CANOPY_SEGMENTS; segment++) {
				double angle0 = TAU * segment / CANOPY_SEGMENTS;
				double angle1 = TAU * (segment + 1) / CANOPY_SEGMENTS;

				float band00 = canopyBand(angle0, rn0, time);
				float band01 = canopyBand(angle0, rn1, time);
				float band10 = canopyBand(angle1, rn0, time);
				float band11 = canopyBand(angle1, rn1, time);
				float edge0 = canopyEdge(rn0);
				float edge1 = canopyEdge(rn1);

				float alpha00 = alphaScale * (0.15F + 0.85F * band00) * edge0;
				float alpha01 = alphaScale * (0.15F + 0.85F * band01) * edge1;
				float alpha10 = alphaScale * (0.15F + 0.85F * band10) * edge0;
				float alpha11 = alphaScale * (0.15F + 0.85F * band11) * edge1;

				int c00 = canopyColor(angle0, rn0, band00, alpha(alpha00), time);
				int c01 = canopyColor(angle0, rn1, band01, alpha(alpha01), time);
				int c10 = canopyColor(angle1, rn0, band10, alpha(alpha10), time);
				int c11 = canopyColor(angle1, rn1, band11, alpha(alpha11), time);

				if (((c00 >>> 24) | (c01 >>> 24) | (c10 >>> 24) | (c11 >>> 24)) == 0) {
					continue;
				}

				float x00 = domeX(rn0, angle0, radius, time);
				float z00 = domeZ(rn0, angle0, radius, time);
				float y00 = domeY(rn0, angle0, radius, height, time);
				float x01 = domeX(rn1, angle0, radius, time);
				float z01 = domeZ(rn1, angle0, radius, time);
				float y01 = domeY(rn1, angle0, radius, height, time);
				float x10 = domeX(rn0, angle1, radius, time);
				float z10 = domeZ(rn0, angle1, radius, time);
				float y10 = domeY(rn0, angle1, radius, height, time);
				float x11 = domeX(rn1, angle1, radius, time);
				float z11 = domeZ(rn1, angle1, radius, time);
				float y11 = domeY(rn1, angle1, radius, height, time);

				quad(vertices, pose,
						x00, y00, z00, c00,
						x01, y01, z01, c01,
						x11, y11, z11, c11,
						x10, y10, z10, c10);
			}
		}
	}

	/**
	 * Tall, close, folded curtains with a hot lower edge and a violet crown.
	 */
	private static void drawCurtains(PoseStack.Pose pose, VertexConsumer vertices, double time, float intensity,
			double radius) {
		float alphaScale = intensity * 0.82F;

		for (int band = 0; band < CURTAIN_BANDS; band++) {
			double center = TAU * band / CURTAIN_BANDS + time * 0.018;
			double spread = 0.62 + 0.12 * Math.sin(time * 0.17 + band * 1.3);
			double baseRadius = 26.0 + band * 4.0 + radius * 0.04
					+ Math.sin(time * 0.21 + band * 1.1) * 3.0;
			float baseHeight = 34.0F + band * 4.0F
					+ (float) Math.sin(time * 0.27 + band * 1.7) * 6.0F;
			float height = 125.0F + band * 9.0F;

			for (int segment = 0; segment < CURTAIN_SEGMENTS; segment++) {
				double u0 = segment / (double) CURTAIN_SEGMENTS;
				double u1 = (segment + 1) / (double) CURTAIN_SEGMENTS;

				double angle0 = center + (u0 - 0.5) * spread;
				double angle1 = center + (u1 - 0.5) * spread;

				float edge0 = (float) Math.sin(Math.PI * u0);
				float edge1 = (float) Math.sin(Math.PI * u1);
				float pulse0 = 0.82F + 0.18F * (float) Math.sin(time * 0.75 + band * 1.7 + u0 * 3.0);
				float pulse1 = 0.82F + 0.18F * (float) Math.sin(time * 0.75 + band * 1.7 + u1 * 3.0);

				double radius0 = curtainRadius(baseRadius, u0, time, band);
				double radius1 = curtainRadius(baseRadius, u1, time, band);

				float bottom0 = baseHeight
						+ (float) Math.sin(time * 0.58 + u0 * 4.2 + band * 1.7) * 5.0F;
				float bottom1 = baseHeight
						+ (float) Math.sin(time * 0.58 + u1 * 4.2 + band * 1.7) * 5.0F;
				float top0 = bottom0 + height
						+ (float) Math.sin(time * 0.43 + u0 * 2.7 + band) * 11.0F;
				float top1 = bottom1 + height
						+ (float) Math.sin(time * 0.43 + u1 * 2.7 + band) * 11.0F;
				float lower0 = bottom0 + (top0 - bottom0) * 0.30F;
				float lower1 = bottom1 + (top1 - bottom1) * 0.30F;
				float mid0 = bottom0 + (top0 - bottom0) * 0.62F;
				float mid1 = bottom1 + (top1 - bottom1) * 0.62F;
				float core0 = bottom0 + (top0 - bottom0) * 0.14F;
				float core1 = bottom1 + (top1 - bottom1) * 0.14F;

				double lowerRadius0 = radius0 + Math.sin(time * 0.35 + u0 * 4.1 + band * 1.4) * 3.0;
				double lowerRadius1 = radius1 + Math.sin(time * 0.35 + u1 * 4.1 + band * 1.4) * 3.0;
				double midRadius0 = radius0 + Math.sin(time * 0.28 + u0 * 3.3 + band * 2.0 + 1.0) * 5.0;
				double midRadius1 = radius1 + Math.sin(time * 0.28 + u1 * 3.3 + band * 2.0 + 1.0) * 5.0;
				double topRadius0 = radius0 + Math.sin(time * 0.22 + u0 * 2.2 + band * 2.4 + 2.0) * 7.0;
				double topRadius1 = radius1 + Math.sin(time * 0.22 + u1 * 2.2 + band * 2.4 + 2.0) * 7.0;

				float x0 = (float) (Math.cos(angle0) * radius0);
				float z0 = (float) (Math.sin(angle0) * radius0);
				float x1 = (float) (Math.cos(angle1) * radius1);
				float z1 = (float) (Math.sin(angle1) * radius1);

				float xLower0 = (float) (Math.cos(angle0) * lowerRadius0);
				float zLower0 = (float) (Math.sin(angle0) * lowerRadius0);
				float xLower1 = (float) (Math.cos(angle1) * lowerRadius1);
				float zLower1 = (float) (Math.sin(angle1) * lowerRadius1);
				float xMid0 = (float) (Math.cos(angle0) * midRadius0);
				float zMid0 = (float) (Math.sin(angle0) * midRadius0);
				float xMid1 = (float) (Math.cos(angle1) * midRadius1);
				float zMid1 = (float) (Math.sin(angle1) * midRadius1);
				float xTop0 = (float) (Math.cos(angle0) * topRadius0);
				float zTop0 = (float) (Math.sin(angle0) * topRadius0);
				float xTop1 = (float) (Math.cos(angle1) * topRadius1);
				float zTop1 = (float) (Math.sin(angle1) * topRadius1);

				float side0 = alphaScale * edge0 * pulse0;
				float side1 = alphaScale * edge1 * pulse1;

				int cBottom0 = color(4, 255, 174, alpha(side0 * 0.40F));
				int cBottom1 = color(4, 255, 174, alpha(side1 * 0.40F));
				int cLower0 = color(92, 255, 226, alpha(side0 * 0.98F));
				int cLower1 = color(92, 255, 226, alpha(side1 * 0.98F));
				int cMid0 = color(124, 126, 255, alpha(side0 * 0.60F));
				int cMid1 = color(124, 126, 255, alpha(side1 * 0.60F));
				int cTop0 = color(214, 84, 255, 0);
				int cTop1 = color(214, 84, 255, 0);

				quad(vertices, pose,
						x0, bottom0, z0, cBottom0,
						x1, bottom1, z1, cBottom1,
						xLower1, lower1, zLower1, cLower1,
						xLower0, lower0, zLower0, cLower0);

				quad(vertices, pose,
						xLower0, lower0, zLower0, cLower0,
						xLower1, lower1, zLower1, cLower1,
						xMid1, mid1, zMid1, cMid1,
						xMid0, mid0, zMid0, cMid0);

				quad(vertices, pose,
						xMid0, mid0, zMid0, cMid0,
						xMid1, mid1, zMid1, cMid1,
						xTop1, top1, zTop1, cTop1,
						xTop0, top0, zTop0, cTop0);

				// A narrow white-hot ribbon hugging the lower edge is what makes the
				// aurora pop against the night instead of reading as a flat wash.
				int cCore0 = color(225, 255, 247, alpha(side0 * 0.85F));
				int cCore1 = color(225, 255, 247, alpha(side1 * 0.85F));
				int cCoreFade0 = color(120, 248, 255, alpha(side0 * 0.20F));
				int cCoreFade1 = color(120, 248, 255, alpha(side1 * 0.20F));

				quad(vertices, pose,
						x0, bottom0, z0, cCore0,
						x1, bottom1, z1, cCore1,
						xLower1, core1, zLower1, cCoreFade1,
						xLower0, core0, zLower0, cCoreFade0);
			}
		}
	}

	private static double curtainRadius(double baseRadius, double u, double time, int band) {
		return baseRadius
				+ Math.sin(u * Math.PI * 2.4 + time * 0.31 + band * 1.8) * 7.0
				+ Math.sin(u * Math.PI * 5.3 - time * 0.20) * 3.0;
	}

	private static float domeX(double rn, double angle, double radius, double time) {
		double ripple = Math.sin(angle * 4.0 + time * 0.18 + rn * 3.5) * (3.0 + 5.0 * rn);
		double r = radius * rn + ripple;
		return (float) (Math.cos(angle) * r);
	}

	private static float domeZ(double rn, double angle, double radius, double time) {
		double ripple = Math.sin(angle * 4.0 + time * 0.18 + rn * 3.5) * (3.0 + 5.0 * rn);
		double r = radius * rn + ripple;
		return (float) (Math.sin(angle) * r);
	}

	private static float domeY(double rn, double angle, double radius, float height, double time) {
		double dome = Math.sqrt(Math.max(0.0, 1.0 - rn * rn));
		double ripple = Math.sin(angle * 3.0 + time * 0.15 + rn * 5.0) * (4.0 + 7.0 * rn)
				+ Math.sin(angle * 6.0 - time * 0.20 - rn * 2.0) * 2.0 * rn;
		return (float) (height * dome + ripple);
	}

	private static float canopyBand(double angle, double rn, double time) {
		double primary = Math.sin(angle * 3.0 + time * 0.16 + rn * 3.0);
		double secondary = Math.sin(angle * 6.0 - time * 0.12 - rn * 4.5 + 1.1);
		double detail = Math.sin(rn * 8.0 + time * 0.22 + angle * 2.2);
		double value = 0.5 + (primary * 0.62 + secondary * 0.26 + detail * 0.12) * 0.5;
		return smoothstep(0.23F, 0.86F, (float) value);
	}

	private static float canopyEdge(double rn) {
		return 1.0F - smoothstep(0.65F, 1.0F, (float) rn);
	}

	private static int canopyColor(double angle, double rn, float band, int alpha, double time) {
		float t = clamp01((float) (0.22 + rn * 0.94 + Math.sin(angle * 2.0 + time * 0.19) * 0.08));
		int rgb;
		if (t < 0.56F) {
			rgb = mix(0x00FFB4, 0x36E6FF, t / 0.56F);
		} else {
			rgb = mix(0x36E6FF, 0x9A62FF, (t - 0.56F) / 0.44F);
		}
		rgb = mix(rgb, 0xE8FFFF, band * band * 0.28F);
		return (alpha << 24) | rgb;
	}

	private static float smoothstep(float edge0, float edge1, float value) {
		float t = clamp01((value - edge0) / (edge1 - edge0));
		return t * t * (3.0F - 2.0F * t);
	}

	private static float clamp01(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static int mix(int from, int to, float amount) {
		float t = clamp01(amount);
		int red = Math.round(((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
		int green = Math.round(((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
		int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (red << 16) | (green << 8) | blue;
	}

	/**
	 * Emits a quad as four triangles (two per winding) because the dragon-ray
	 * layer uses TRIANGLES mode rather than QUADS. Emitting both windings keeps
	 * the canopy and curtains visible from every viewing angle.
	 */
	private static void quad(VertexConsumer vertices, PoseStack.Pose pose,
			float x0, float y0, float z0, int c0,
			float x1, float y1, float z1, int c1,
			float x2, float y2, float z2, int c2,
			float x3, float y3, float z3, int c3) {
		// Front face.
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x1, y1, z1, c1);
		put(vertices, pose, x2, y2, z2, c2);
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x2, y2, z2, c2);
		put(vertices, pose, x3, y3, z3, c3);

		// Back face, reversed winding.
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x2, y2, z2, c2);
		put(vertices, pose, x1, y1, z1, c1);
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x3, y3, z3, c3);
		put(vertices, pose, x2, y2, z2, c2);
	}

	private static void put(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z, int color) {
		vertices.addVertex(pose, x, y, z).setColor(color);
	}

	private static int alpha(float amount) {
		return clampAlpha(Math.round(amount * 255.0F));
	}

	private static int color(int red, int green, int blue, int alpha) {
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	private static int clampAlpha(int alpha) {
		return Math.max(0, Math.min(255, alpha));
	}
}
