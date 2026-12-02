package com.kapi.client.render;

import com.kapi.client.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;

/**
 * Draws the aurora curtains as camera-relative additive ribbons. The geometry is
 * submitted with the normal entity pass, so terrain still occludes it naturally.
 */
public final class AuroraSkyRenderer {
	private static final int BANDS = 5;
	// 18 segments still reads as a smooth curve while cutting aurora vertices by a quarter.
	private static final int SEGMENTS = 18;

	private AuroraSkyRenderer() {
	}

	public static void render(WorldRenderContext context) {
		if (!Modules.CUSTOM_SKY.auroraActive()) {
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
		// Keep the curtains inside the far plane even on small render distances.
		double viewDistance = minecraft.options.renderDistance().get() * 16.0;
		double radius = Math.max(38.0, Math.min(82.0, viewDistance * 0.62));
		context.commandQueue().submitCustomGeometry(matrices, RenderTypes.dragonRays(),
				(pose, vertices) -> draw(pose, vertices, time, intensity, radius));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer vertices, double time, float intensity, double radiusBase) {
		if (intensity <= 0.01F) {
			return;
		}

		float alphaScale = intensity * 0.24F;

		for (int band = 0; band < BANDS; band++) {
			double center = Math.PI * 2.0 * band / BANDS + time * 0.015;
			double spread = 0.72 + 0.08 * Math.sin(time * 0.17 + band * 1.3);
			double radius = radiusBase + band * 6.0;
			float baseHeight = 54.0F + band * 6.0F;
			float bandHeight = 50.0F + band * 4.0F;

			for (int i = 0; i < SEGMENTS; i++) {
				double u0 = i / (double) SEGMENTS;
				double u1 = (i + 1) / (double) SEGMENTS;
				double a0 = center + (u0 - 0.5) * spread;
				double a1 = center + (u1 - 0.5) * spread;

				float wave0 = (float) Math.sin(time * 0.6 + i * 0.45 + band * 1.9);
				float wave1 = (float) Math.sin(time * 0.6 + (i + 1) * 0.45 + band * 1.9);
				float edge0 = (float) Math.sin(Math.PI * u0);
				float edge1 = (float) Math.sin(Math.PI * u1);
				float pulse = (float) (0.82 + 0.18 * Math.sin(time * 0.8 + band * 1.3));

				float bottom0 = baseHeight + wave0 * 4.0F;
				float bottom1 = baseHeight + wave1 * 4.0F;
				float top0 = bottom0 + bandHeight + wave0 * 10.0F;
				float top1 = bottom1 + bandHeight + wave1 * 10.0F;
				float mid0 = (bottom0 + top0) * 0.5F;
				float mid1 = (bottom1 + top1) * 0.5F;

				int alpha0 = clampAlpha(Math.round(alphaScale * pulse * edge0 * 255.0F));
				int alpha1 = clampAlpha(Math.round(alphaScale * pulse * edge1 * 255.0F));

				// Camera-relative space: keep the aurora centred on the viewer, not the world origin.
				float x0 = (float) (Math.cos(a0) * radius);
				float z0 = (float) (Math.sin(a0) * radius);
				float x1 = (float) (Math.cos(a1) * radius);
				float z1 = (float) (Math.sin(a1) * radius);

				int redLow = 35;
				int greenLow = 200;
				int blueLow = 140;
				int redMid = 70 + band * 12;
				int greenMid = 255;
				int blueMid = 200;
				int redTop = 150 + band * 10;
				int greenTop = 120;
				int blueTop = 255;

				int low = color(redLow, greenLow, blueLow, 0);
				int midA = color(redMid, greenMid, blueMid, alpha0);
				int midB = color(redMid, greenMid, blueMid, alpha1);
				int top = color(redTop, greenTop, blueTop, 0);

				// Lower curtain: fades in from the horizon.
				quad(vertices, pose,
						x0, bottom0, z0, low,
						x1, bottom1, z1, low,
						x1, mid1, z1, midB,
						x0, mid0, z0, midA);

				// Upper curtain: fades out into the night.
				quad(vertices, pose,
						x0, mid0, z0, midA,
						x1, mid1, z1, midB,
						x1, top1, z1, top,
						x0, top0, z0, top);
			}
		}
	}

	/**
	 * Emits a quad as four triangles (two per winding) because the dragon-ray
	 * layer uses TRIANGLES mode rather than QUADS. Emitting both windings keeps
	 * the curtains visible regardless of the pipeline's cull setting.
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

	private static int color(int red, int green, int blue, int alpha) {
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	private static int clampAlpha(int alpha) {
		return Math.max(0, Math.min(255, alpha));
	}
}
