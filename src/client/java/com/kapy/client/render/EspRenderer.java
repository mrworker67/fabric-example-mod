package com.kapy.client.render;

import com.kapy.Kapy;
import com.kapy.client.module.Modules;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Draws the ESP boxes at the end of the main world pass, so translucent water
 * and everything else in the world has already been drawn underneath them.
 */
public final class EspRenderer {
	private static boolean failed;
	private static ClientLevel lastLevel;

	private EspRenderer() {
	}

	public static void render(WorldRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}

		// A transient error during a world change should not disable ESP forever.
		if (minecraft.level != lastLevel) {
			lastLevel = minecraft.level;
			failed = false;
		}
		if (failed) {
			return;
		}

		boolean storage = Modules.STORAGE_ESP.isEnabled();
		boolean players = Modules.PLAYER_ESP.isEnabled();
		boolean vanish = Modules.ANTI_VANISH.isEnabled();
		if (!storage && !players && !vanish) {
			return;
		}

		if (!(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) {
			return;
		}

		RenderType type = EspRenderType.get();
		if (type == null) {
			return;
		}

		Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
		var forward = minecraft.gameRenderer.getMainCamera().forwardVector();
		boolean started = false;

		try {
			VertexConsumer vertices = buffers.getBuffer(type);
			started = true;

			if (storage) {
				int color = Modules.STORAGE_ESP.color();
				float thickness = Modules.STORAGE_ESP.thickness();
				List<AABB> boxes = Modules.STORAGE_ESP.boxes();
				boolean tracers = Modules.STORAGE_ESP.tracers();
				float tracerThickness = Modules.STORAGE_ESP.tracerThickness();
				for (AABB box : boxes) {
					drawBox(vertices, box, camera, color, thickness);
				}
				// Only the nearest boxes get tracers; otherwise a full scan can draw
				// hundreds of ribbons and tank the frame rate.
				if (tracers) {
					for (AABB box : Modules.STORAGE_ESP.tracerBoxes()) {
						drawTracer(vertices, box, camera, forward.x(), forward.y(), forward.z(), color, tracerThickness);
					}
				}
			}

			if (players) {
				int color = Modules.PLAYER_ESP.color();
				float thickness = Modules.PLAYER_ESP.thickness();
				boolean tracers = Modules.PLAYER_ESP.tracers();
				float tracerThickness = Modules.PLAYER_ESP.tracerThickness();
				for (AbstractClientPlayer player : minecraft.level.players()) {
					if (player == minecraft.player) {
						continue;
					}
					AABB box = player.getBoundingBox().inflate(0.02);
					drawBox(vertices, box, camera, color, thickness);
					if (tracers) {
						drawTracer(vertices, box, camera, forward.x(), forward.y(), forward.z(), color, tracerThickness);
					}
				}
			}

			if (vanish) {
				int color = Modules.ANTI_VANISH.color();
				boolean tracers = Modules.ANTI_VANISH.tracers();
				for (AABB box : Modules.ANTI_VANISH.boxes()) {
					drawBox(vertices, box, camera, color, 2.0F);
					if (tracers) {
						drawTracer(vertices, box, camera, forward.x(), forward.y(), forward.z(), color, 2.0F);
					}
				}
			}
		} catch (RuntimeException exception) {
			failed = true;
			Kapy.LOGGER.warn("ESP rendering failed; disabling it for this session", exception);
		} finally {
			if (started) {
				buffers.endBatch(type);
			}
		}
	}

	private static void drawBox(VertexConsumer vertices, AABB box, Vec3 camera, int color, float pixels) {
		double minX = box.minX - camera.x;
		double minY = box.minY - camera.y;
		double minZ = box.minZ - camera.z;
		double maxX = box.maxX - camera.x;
		double maxY = box.maxY - camera.y;
		double maxZ = box.maxZ - camera.z;

		double centerX = (box.minX + box.maxX) * 0.5 - camera.x;
		double centerY = (box.minY + box.maxY) * 0.5 - camera.y;
		double centerZ = (box.minZ + box.maxZ) * 0.5 - camera.z;
		double distance = Math.sqrt(centerX * centerX + centerY * centerY + centerZ * centerZ);
		double half = worldThickness(distance, pixels) * 0.5;

		// Four edges along each axis.
		edgeX(vertices, minX, maxX, minY, minZ, half, color);
		edgeX(vertices, minX, maxX, minY, maxZ, half, color);
		edgeX(vertices, minX, maxX, maxY, minZ, half, color);
		edgeX(vertices, minX, maxX, maxY, maxZ, half, color);
		edgeY(vertices, minY, maxY, minX, minZ, half, color);
		edgeY(vertices, minY, maxY, minX, maxZ, half, color);
		edgeY(vertices, minY, maxY, maxX, minZ, half, color);
		edgeY(vertices, minY, maxY, maxX, maxZ, half, color);
		edgeZ(vertices, minZ, maxZ, minX, minY, half, color);
		edgeZ(vertices, minZ, maxZ, minX, maxY, half, color);
		edgeZ(vertices, minZ, maxZ, maxX, minY, half, color);
		edgeZ(vertices, minZ, maxZ, maxX, maxY, half, color);
	}

	/**
	 * Draws a camera-facing ribbon from the crosshair (a point on the view axis)
	 * to the centre of the box. Both ends use a distance-scaled width so the line
	 * keeps the configured on-screen thickness.
	 */
	private static void drawTracer(VertexConsumer vertices, AABB box, Vec3 camera,
			double forwardX, double forwardY, double forwardZ, int color, float pixels) {
		double endX = (box.minX + box.maxX) * 0.5 - camera.x;
		double endY = (box.minY + box.maxY) * 0.5 - camera.y;
		double endZ = (box.minZ + box.maxZ) * 0.5 - camera.z;
		double startX = forwardX * 0.4;
		double startY = forwardY * 0.4;
		double startZ = forwardZ * 0.4;

		double dirX = endX - startX;
		double dirY = endY - startY;
		double dirZ = endZ - startZ;
		double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
		if (length < 0.05) {
			return;
		}

		// Ribbon normal points at the camera, so the quad is seen face-on.
		double midX = (startX + endX) * 0.5;
		double midY = (startY + endY) * 0.5;
		double midZ = (startZ + endZ) * 0.5;
		double sideX = dirY * -midZ - dirZ * -midY;
		double sideY = dirZ * -midX - dirX * -midZ;
		double sideZ = dirX * -midY - dirY * -midX;
		double sideLength = Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);

		if (sideLength < 1.0E-4) {
			// Looking straight down the tracer: use "up" as the fallback plane.
			sideX = -dirZ;
			sideY = 0.0;
			sideZ = dirX;
			sideLength = Math.sqrt(sideX * sideX + sideZ * sideZ);
			if (sideLength < 1.0E-4) {
				return;
			}
		}

		double startDistance = Math.sqrt(startX * startX + startY * startY + startZ * startZ);
		double endDistance = Math.sqrt(endX * endX + endY * endY + endZ * endZ);
		double startHalf = worldThickness(startDistance, pixels) * 0.5;
		double endHalf = worldThickness(endDistance, pixels) * 0.5;
		double normalX = sideX / sideLength;
		double normalY = sideY / sideLength;
		double normalZ = sideZ / sideLength;

		quad(vertices,
				startX + normalX * startHalf, startY + normalY * startHalf, startZ + normalZ * startHalf,
				endX + normalX * endHalf, endY + normalY * endHalf, endZ + normalZ * endHalf,
				endX - normalX * endHalf, endY - normalY * endHalf, endZ - normalZ * endHalf,
				startX - normalX * startHalf, startY - normalY * startHalf, startZ - normalZ * startHalf,
				color);
	}

	private static void edgeX(VertexConsumer vertices, double x0, double x1, double y, double z,
			double half, int color) {
		cuboid(vertices, x0, y - half, z - half, x1, y + half, z + half, color);
	}

	private static void edgeY(VertexConsumer vertices, double y0, double y1, double x, double z,
			double half, int color) {
		cuboid(vertices, x - half, y0, z - half, x + half, y1, z + half, color);
	}

	private static void edgeZ(VertexConsumer vertices, double z0, double z1, double x, double y,
			double half, int color) {
		cuboid(vertices, x - half, y - half, z0, x + half, y + half, z1, color);
	}

	private static void cuboid(VertexConsumer vertices, double x0, double y0, double z0,
			double x1, double y1, double z1, int color) {
		quad(vertices, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, color);
		quad(vertices, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
		quad(vertices, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, color);
		quad(vertices, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, color);
		quad(vertices, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0, color);
		quad(vertices, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, color);
	}

	private static void quad(VertexConsumer vertices,
			double x0, double y0, double z0,
			double x1, double y1, double z1,
			double x2, double y2, double z2,
			double x3, double y3, double z3, int color) {
		vertex(vertices, x0, y0, z0, color);
		vertex(vertices, x1, y1, z1, color);
		vertex(vertices, x2, y2, z2, color);
		vertex(vertices, x3, y3, z3, color);
	}

	private static void vertex(VertexConsumer vertices, double x, double y, double z, int color) {
		vertices.addVertex((float) x, (float) y, (float) z).setColor(color);
	}

	/**
	 * Converts the configured pixel-like thickness to world units for the
	 * distance of the box, so the outline keeps a steady on-screen width.
	 */
	private static double worldThickness(double distance, float pixels) {
		Minecraft minecraft = Minecraft.getInstance();
		double fov = Math.toRadians(minecraft.options.fov().get());
		double screenHeight = Math.max(1.0, minecraft.getWindow().getHeight());
		double thickness = pixels * 2.0 * Math.max(0.05, distance) * Math.tan(fov * 0.5) / screenHeight;
		return Math.max(1.0E-5, thickness);
	}
}
