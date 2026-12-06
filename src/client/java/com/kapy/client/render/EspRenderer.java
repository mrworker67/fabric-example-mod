package com.kapy.client.render;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.StorageEspModule;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Draws ESP as a screen-space overlay on top of the world.
 *
 * <p>Projecting the boxes ourselves and painting them with the GUI pipeline is
 * deliberate: the world render pass gave this client a stale pose plus a
 * hand-built shader pipeline, so nothing reached the screen. The GUI pipeline is
 * already proven by the menus and the HUD, and screen coordinates are absolute
 * pixels, so an outline can no longer be transformed into empty space.</p>
 */
public final class EspRenderer {
	private static final double MAX_DISTANCE = 160.0;
	private static final int MAX_BOXES = 192;
	private static final int MAX_TRACERS = 28;
	private static final float NEAR_PLANE = 0.08F;
	private static final int[][] EDGES = {
			{0, 1}, {2, 3}, {4, 5}, {6, 7},
			{0, 2}, {1, 3}, {4, 6}, {5, 7},
			{0, 4}, {1, 5}, {2, 6}, {3, 7}
	};

	private EspRenderer() {
	}

	public static void render(GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}

		boolean storage = Modules.STORAGE_ESP.isEnabled();
		boolean players = Modules.PLAYER_ESP.isEnabled();
		boolean vanish = Modules.ANTI_VANISH.isEnabled();
		if (!storage && !players && !vanish) {
			return;
		}

		Camera camera = minecraft.gameRenderer.getMainCamera();
		if (!camera.isInitialized()) {
			return;
		}

		Projector projector = projector(minecraft, camera, graphics.guiWidth(), graphics.guiHeight());
		if (projector == null) {
			return;
		}

		Vec3 self = minecraft.player.position();
		// One shared pulse keeps every box breathing together instead of each
		// element flickering on its own clock.
		float pulse = 0.86F + 0.14F * (float) Math.sin(System.nanoTime() / 1_000_000_000.0 * 2.1);
		if (storage) {
			drawStorage(graphics, projector, self, pulse);
		}
		if (players) {
			drawPlayers(graphics, projector, minecraft, pulse);
		}
		if (vanish) {
			drawVanish(graphics, projector, pulse);
		}
	}

	private static Projector projector(Minecraft minecraft, Camera camera, int width, int height) {
		if (width <= 0 || height <= 0) {
			return null;
		}

		Vector3fc source = camera.forwardVector();
		Vector3f forward = new Vector3f(source.x(), source.y(), source.z());
		if (forward.lengthSquared() < 1.0E-6F) {
			return null;
		}
		forward.normalize();

		// right = forward x worldUp, so screen +x points to the player's right.
		Vector3f right = new Vector3f(forward).cross(0.0F, 1.0F, 0.0F);
		if (right.lengthSquared() < 1.0E-6F) {
			// Looking straight up or down: any horizontal axis is fine.
			right.set(forward).cross(0.0F, 0.0F, 1.0F);
		}
		if (right.lengthSquared() < 1.0E-6F) {
			return null;
		}
		right.normalize();

		Vector3f up = new Vector3f(right).cross(forward).normalize();

		// Use the exact matrix the level was drawn with. Rebuilding it needs the
		// current FOV, and getProjectionMatrix(float) takes degrees, not a partial
		// tick, which used to squeeze every box into a ~1 degree cone.
		Matrix4f projection = WorldProjection.matrix();
		if (projection == null) {
			float fov = minecraft.options.fov().get().floatValue();
			projection = new Matrix4f().perspective((float) Math.toRadians(fov),
					width / (float) height, 0.05F, 1000.0F);
		}
		Vec3 position = camera.position();

		return new Projector(right, up, forward, projection,
				position.x, position.y, position.z, width, height);
	}

	private static void drawStorage(GuiGraphics graphics, Projector projector, Vec3 self, float pulse) {
		float thickness = Modules.STORAGE_ESP.thickness();
		double maxDistance = MAX_DISTANCE * MAX_DISTANCE;
		int drawn = 0;
		int labels = 0;

		for (StorageEspModule.Box box : Modules.STORAGE_ESP.boxes()) {
			if (drawn >= MAX_BOXES) {
				break;
			}
			AABB bounds = box.bounds();
			double centerX = (bounds.minX + bounds.maxX) * 0.5;
			double centerY = (bounds.minY + bounds.maxY) * 0.5;
			double centerZ = (bounds.minZ + bounds.maxZ) * 0.5;
			double distanceSq = squaredDistance(self, centerX, centerY, centerZ);
			if (distanceSq > maxDistance) {
				continue;
			}

			ScreenBox screen = drawBox(graphics, projector, bounds, box.color(), thickness, pulse);
			drawn++;

			// Tag only the closest storage: a wall of chest labels is just noise.
			if (screen != null && labels < 8 && distanceSq <= 40.0 * 40.0
					&& screen.width() >= 16 && screen.height() >= 14) {
				drawTag(graphics, projector, screen, box.label(), box.color());
				labels++;
			}
		}

		if (Modules.STORAGE_ESP.tracers()) {
			float tracerThickness = Modules.STORAGE_ESP.tracerThickness();
			int tracers = 0;
			for (StorageEspModule.Box box : Modules.STORAGE_ESP.tracerBoxes()) {
				if (tracers >= MAX_TRACERS) {
					break;
				}
				drawTracer(graphics, projector, box.bounds(), box.color(), tracerThickness);
				tracers++;
			}
		}
	}

	private static void drawPlayers(GuiGraphics graphics, Projector projector, Minecraft minecraft, float pulse) {
		int color = Modules.PLAYER_ESP.color();
		float thickness = Modules.PLAYER_ESP.thickness();
		boolean tracers = Modules.PLAYER_ESP.tracers();
		float tracerThickness = Modules.PLAYER_ESP.tracerThickness();
		double maxDistance = MAX_DISTANCE * MAX_DISTANCE;

		// The world (and the camera) render at an interpolated position, while the
		// hitbox only updates once per tick. Without this the boxes trail players by
		// up to a tick, which is very obvious while zoomed in.
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);

		for (AbstractClientPlayer player : minecraft.level.players()) {
			if (player == minecraft.player) {
				continue;
			}
			if (minecraft.player.distanceToSqr(player) > maxDistance) {
				continue;
			}

			double x = Mth.lerp(partialTick, player.xOld, player.getX());
			double y = Mth.lerp(partialTick, player.yOld, player.getY());
			double z = Mth.lerp(partialTick, player.zOld, player.getZ());
			AABB box = player.getBoundingBox()
					.move(x - player.getX(), y - player.getY(), z - player.getZ())
					.inflate(0.02);

			ScreenBox screen = drawBox(graphics, projector, box, color, thickness, pulse);
			if (screen != null && screen.width() >= 6 && screen.height() >= 8) {
				double distance = Math.sqrt(squaredDistance(projector, box));
				float health = clamp01(player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
				drawHealthBar(graphics, screen, health);
				drawNameTag(graphics, projector, screen, player.getGameProfile().name(), distance, color);
			}
			if (tracers) {
				drawTracer(graphics, projector, box, color, tracerThickness);
			}
		}
	}

	private static void drawVanish(GuiGraphics graphics, Projector projector, float pulse) {
		int color = Modules.ANTI_VANISH.color();
		boolean boxes = Modules.ANTI_VANISH.showBoxes();
		boolean tracers = Modules.ANTI_VANISH.tracers();
		int labels = 0;

		for (AABB box : Modules.ANTI_VANISH.boxes()) {
			ScreenBox screen = boxes ? drawBox(graphics, projector, box, color, 2.0F, pulse) : null;
			if (tracers) {
				drawTracer(graphics, projector, box, color, 2.0F);
			}
			if (screen != null && labels < 3 && screen.width() >= 14 && screen.height() >= 12) {
				drawTag(graphics, projector, screen, "VANISHED", color);
				labels++;
			}
		}
	}

	private static ScreenBox drawBox(GuiGraphics graphics, Projector projector, AABB box, int color,
			float thickness, float pulse) {
		float[] view = new float[24];
		int ahead = 0;

		for (int corner = 0; corner < 8; corner++) {
			double x = (corner & 1) == 0 ? box.minX : box.maxX;
			double y = (corner & 2) == 0 ? box.minY : box.maxY;
			double z = (corner & 4) == 0 ? box.minZ : box.maxZ;
			double dx = x - projector.cameraX;
			double dy = y - projector.cameraY;
			double dz = z - projector.cameraZ;

			float viewX = (float) (dx * projector.right.x + dy * projector.right.y + dz * projector.right.z);
			float viewY = (float) (dx * projector.up.x + dy * projector.up.y + dz * projector.up.z);
			float viewZ = (float) (dx * projector.forward.x + dy * projector.forward.y + dz * projector.forward.z);

			view[corner * 3] = viewX;
			view[corner * 3 + 1] = viewY;
			view[corner * 3 + 2] = viewZ;
			if (viewZ > NEAR_PLANE) {
				ahead++;
			}
		}

		if (ahead == 0) {
			return null;
		}

		float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		float[] point = new float[2];
		int projected = 0;

		// Clip every box edge against the near plane before projecting. Corners
		// behind the camera used to be dropped (close boxes vanished) or clamped
		// to the screen edge (boxes ballooned); clipping keeps the silhouette
		// correct at every distance, including while zooming.
		for (int[] edge : EDGES) {
			int a = edge[0];
			int b = edge[1];
			float az = view[a * 3 + 2];
			float bz = view[b * 3 + 2];
			boolean aAhead = az > NEAR_PLANE;
			boolean bAhead = bz > NEAR_PLANE;
			if (!aAhead && !bAhead) {
				continue;
			}

			if (aAhead) {
				projected += include(projector, view[a * 3], view[a * 3 + 1], az, bounds, point);
			}
			if (bAhead) {
				projected += include(projector, view[b * 3], view[b * 3 + 1], bz, bounds, point);
			}
			if (aAhead != bAhead) {
				float t = (NEAR_PLANE - az) / (bz - az);
				float ix = view[a * 3] + (view[b * 3] - view[a * 3]) * t;
				float iy = view[a * 3 + 1] + (view[b * 3 + 1] - view[a * 3 + 1]) * t;
				projected += include(projector, ix, iy, NEAR_PLANE + 1.0E-4F, bounds, point);
			}
		}

		if (projected < 3) {
			return null;
		}

		int x0 = clampX((int) bounds[0], projector.width());
		int x1 = clampX((int) bounds[2], projector.width());
		int y0 = clampY((int) bounds[1], projector.height());
		int y1 = clampY((int) bounds[3], projector.height());
		int width = x1 - x0;
		int height = y1 - y0;
		if (width < 1 || height < 1) {
			return null;
		}

		// A box right next to the camera can cover most of the view; keep its
		// outline but skip the translucent wash so it never tints the screen.
		long area = (long) width * (long) height;
		long screen = (long) projector.width() * (long) projector.height();
		if (screen <= 0 || area <= screen * 65L / 100L) {
			graphics.fillGradient(x0, y0, x1, y1, withAlpha(color, 10), withAlpha(color, 34));
		}

		// Two faint rings outside the box read as a soft glow and make the
		// outline pop without a shader or a texture.
		graphics.renderOutline(x0 - 2, y0 - 2, width + 4, height + 4,
				withAlpha(color, Math.round(14 * pulse)));
		graphics.renderOutline(x0 - 1, y0 - 1, width + 2, height + 2,
				withAlpha(color, Math.round(34 * pulse)));
		graphics.renderOutline(x0, y0, width, height, withAlpha(color, Math.round(205 * pulse)));

		int arm = Math.max(4, Math.min(16, Math.min(width, height) / 3));
		int edge = Math.max(1, Math.round(thickness));
		int solid = withAlpha(color, Math.round(245 * pulse));
		bracket(graphics, x0, y0, 1, 1, arm, edge, solid);
		bracket(graphics, x1, y0, -1, 1, arm, edge, solid);
		bracket(graphics, x0, y1, 1, -1, arm, edge, solid);
		bracket(graphics, x1, y1, -1, -1, arm, edge, solid);

		return new ScreenBox(x0, y0, x1, y1);
	}

	private static int include(Projector projector, float viewX, float viewY, float viewZ,
			float[] bounds, float[] point) {
		if (!projector.projectView(viewX, viewY, viewZ, point)) {
			return 0;
		}
		bounds[0] = Math.min(bounds[0], point[0]);
		bounds[1] = Math.min(bounds[1], point[1]);
		bounds[2] = Math.max(bounds[2], point[0]);
		bounds[3] = Math.max(bounds[3], point[1]);
		return 1;
	}

	private static void bracket(GuiGraphics graphics, int x, int y, int dx, int dy, int arm, int thickness, int color) {
		int horizontalStart = Math.min(x, x + dx * arm);
		int horizontalEnd = Math.max(x, x + dx * arm);
		int horizontalY = dy > 0 ? y : y - thickness + 1;
		graphics.fill(horizontalStart, horizontalY, horizontalEnd, horizontalY + thickness, color);

		int verticalStart = Math.min(y, y + dy * arm);
		int verticalEnd = Math.max(y, y + dy * arm);
		int verticalX = dx > 0 ? x : x - thickness + 1;
		graphics.fill(verticalX, verticalStart, verticalX + thickness, verticalEnd, color);
	}

	private static void drawTracer(GuiGraphics graphics, Projector projector, AABB box, int color, float thickness) {
		float[] target = new float[2];
		boolean visible = projector.project(
				(box.minX + box.maxX) * 0.5,
				(box.minY + box.maxY) * 0.5,
				(box.minZ + box.maxZ) * 0.5,
				target);
		if (!visible) {
			return;
		}

		// Tracers only belong to boxes the overlay actually draws.
		double distance = Math.sqrt(squaredDistance(projector, box));
		if (distance > MAX_DISTANCE) {
			return;
		}

		// Tracers start on the crosshair, dead centre of the screen. The anchor is
		// a fixed pixel, so view bobbing can never drag it around.
		float centerX = projector.width() * 0.5F;
		float centerY = projector.height() * 0.5F;
		line(graphics, centerX, centerY, target[0], target[1], thickness + 2.5F, withAlpha(color, 28));
		line(graphics, centerX, centerY, target[0], target[1], thickness, withAlpha(color, 225));

		// A tiny hot dot at the target end finishes the line.
		int tipX = Math.round(target[0]);
		int tipY = Math.round(target[1]);
		graphics.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, withAlpha(color, 245));
	}

	/**
	 * A thick line painted as short fills. Steps are capped so a full screen of
	 * tracers stays cheap.
	 */
	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1,
			float thickness, int color) {
		int steps = (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 3.0);
		steps = Math.max(1, Math.min(steps, 220));
		int edge = Math.max(1, Math.round(thickness));

		for (int step = 0; step <= steps; step++) {
			float amount = step / (float) steps;
			int x = Math.round(x0 + (x1 - x0) * amount);
			int y = Math.round(y0 + (y1 - y0) * amount);
			graphics.fill(x, y, x + edge, y + edge, color);
		}
	}

	private static void drawNameTag(GuiGraphics graphics, Projector projector, ScreenBox box, String name,
			double distance, int accent) {
		if (name == null || name.isEmpty()) {
			return;
		}

		Font font = Minecraft.getInstance().font;
		String label = name.length() > 22 ? name.substring(0, 22) + "..." : name;
		String metres = Math.round(distance) + "m";
		int padding = 3;
		int pillWidth = font.width(label) + 4 + font.width(metres) + padding * 2;
		int pillHeight = 12;
		if (pillWidth > projector.width() - 4) {
			return;
		}

		int x = box.centerX() - pillWidth / 2;
		int y = box.y0 - pillHeight - 3;
		if (y < 2) {
			y = box.y1 + 3;
		}
		x = Math.max(2, Math.min(projector.width() - pillWidth - 2, x));
		y = Math.max(1, Math.min(projector.height() - pillHeight - 1, y));

		KapyTheme.roundedRect(graphics, x, y, pillWidth, pillHeight, 3, 0xD20A0A0E);
		graphics.fill(x + 2, y, x + pillWidth - 2, y + 1, withAlpha(accent, 190));
		graphics.drawString(font, label, x + padding, y + 2, 0xFFFFFFFF, true);
		graphics.drawString(font, metres, x + padding + font.width(label) + 4, y + 2,
				withAlpha(0xFFFFFF, 145), true);
	}

	private static void drawTag(GuiGraphics graphics, Projector projector, ScreenBox box, String text, int accent) {
		if (text == null || text.isEmpty()) {
			return;
		}

		Font font = Minecraft.getInstance().font;
		String label = text.length() > 18 ? text.substring(0, 18) : text;
		int pillWidth = font.width(label) + 8;
		int pillHeight = 11;
		if (pillWidth > projector.width() - 4) {
			return;
		}

		int x = box.centerX() - pillWidth / 2;
		int y = box.y0 - pillHeight - 2;
		if (y < 1) {
			y = box.y1 + 2;
		}
		x = Math.max(2, Math.min(projector.width() - pillWidth - 2, x));
		y = Math.max(1, Math.min(projector.height() - pillHeight - 1, y));

		KapyTheme.roundedRect(graphics, x, y, pillWidth, pillHeight, 3, 0xB80A0A0E);
		graphics.fill(x + 2, y, x + pillWidth - 2, y + 1, withAlpha(accent, 175));
		graphics.drawString(font, label, x + 4, y + 2, 0xE6FFFFFF, true);
	}

	private static void drawHealthBar(GuiGraphics graphics, ScreenBox box, float fraction) {
		int height = Math.min(box.height(), 140);
		if (height < 6) {
			return;
		}

		int top = box.y1 - height;
		int x = box.x0 - 5;
		if (x < 1) {
			x = box.x0 + 2;
		}

		graphics.fill(x - 1, top - 1, x + 4, top + height + 1, 0x78000000);
		graphics.fill(x, top, x + 3, top + height, 0xB0000000);
		int filled = Math.round(height * clamp01(fraction));
		if (filled > 0) {
			graphics.fill(x, top + height - filled, x + 3, top + height, healthColor(fraction));
		}
	}

	private static int healthColor(float fraction) {
		float value = clamp01(fraction);
		if (value > 0.5F) {
			return lerpColor(0xFFFFD24A, 0xFF45F07A, (value - 0.5F) * 2.0F);
		}
		return lerpColor(0xFFFF3B4A, 0xFFFFD24A, value * 2.0F);
	}

	private static int lerpColor(int from, int to, float amount) {
		float t = clamp01(amount);
		int red = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
		int green = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
		int blue = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
		return 0xFF000000 | (red << 16) | (green << 8) | blue;
	}

	private static float clamp01(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private record ScreenBox(int x0, int y0, int x1, int y1) {
		private int width() {
			return this.x1 - this.x0;
		}

		private int height() {
			return this.y1 - this.y0;
		}

		private int centerX() {
			return (this.x0 + this.x1) / 2;
		}
	}

	private static double squaredDistance(Projector projector, AABB box) {
		double dx = (box.minX + box.maxX) * 0.5 - projector.cameraX;
		double dy = (box.minY + box.maxY) * 0.5 - projector.cameraY;
		double dz = (box.minZ + box.maxZ) * 0.5 - projector.cameraZ;
		return dx * dx + dy * dy + dz * dz;
	}

	private static int withAlpha(int color, int alpha) {
		int clamped = Math.max(0, Math.min(255, alpha));
		return (clamped << 24) | (color & 0xFFFFFF);
	}

	private static int clampX(int value, int width) {
		return Math.max(0, Math.min(width, value));
	}

	private static int clampY(int value, int height) {
		return Math.max(0, Math.min(height, value));
	}

	private static double squaredDistance(Vec3 from, double x, double y, double z) {
		double dx = from.x - x;
		double dy = from.y - y;
		double dz = from.z - z;
		return dx * dx + dy * dy + dz * dz;
	}

	private record Projector(Vector3f right, Vector3f up, Vector3f forward, Matrix4f projection,
			double cameraX, double cameraY, double cameraZ, int width, int height) {
		private boolean project(double x, double y, double z, float[] out) {
			double dx = x - this.cameraX;
			double dy = y - this.cameraY;
			double dz = z - this.cameraZ;

			double viewX = dx * this.right.x + dy * this.right.y + dz * this.right.z;
			double viewY = dx * this.up.x + dy * this.up.y + dz * this.up.z;
			double viewZ = dx * this.forward.x + dy * this.forward.y + dz * this.forward.z;
			return projectView((float) viewX, (float) viewY, (float) viewZ, out);
		}

		private boolean projectView(float viewX, float viewY, float viewZ, float[] out) {
			if (viewZ <= NEAR_PLANE) {
				return false;
			}

			Vector4f clip = this.projection.transform(new Vector4f(viewX, viewY, -viewZ, 1.0F));
			if (clip.w <= 1.0E-4F) {
				return false;
			}

			float ndcX = clip.x / clip.w;
			float ndcY = clip.y / clip.w;
			if (!Float.isFinite(ndcX) || !Float.isFinite(ndcY)) {
				return false;
			}

			out[0] = (ndcX * 0.5F + 0.5F) * this.width;
			out[1] = (0.5F - ndcY * 0.5F) * this.height;
			return true;
		}
	}
}
