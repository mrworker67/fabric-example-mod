package com.kapy.client.render;

import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.StorageEspModule;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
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
		if (storage) {
			drawStorage(graphics, projector, self);
		}
		if (players) {
			drawPlayers(graphics, projector, minecraft);
		}
		if (vanish) {
			drawVanish(graphics, projector);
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

	private static void drawStorage(GuiGraphics graphics, Projector projector, Vec3 self) {
		float thickness = Modules.STORAGE_ESP.thickness();
		double maxDistance = MAX_DISTANCE * MAX_DISTANCE;
		int drawn = 0;

		for (StorageEspModule.Box box : Modules.STORAGE_ESP.boxes()) {
			if (drawn >= MAX_BOXES) {
				break;
			}
			AABB bounds = box.bounds();
			double centerX = (bounds.minX + bounds.maxX) * 0.5;
			double centerY = (bounds.minY + bounds.maxY) * 0.5;
			double centerZ = (bounds.minZ + bounds.maxZ) * 0.5;
			if (squaredDistance(self, centerX, centerY, centerZ) > maxDistance) {
				continue;
			}
			drawBox(graphics, projector, bounds, box.color(), thickness);
			drawn++;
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

	private static void drawPlayers(GuiGraphics graphics, Projector projector, Minecraft minecraft) {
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

			drawBox(graphics, projector, box, color, thickness);
			if (tracers) {
				drawTracer(graphics, projector, box, color, tracerThickness);
			}
		}
	}

	private static void drawVanish(GuiGraphics graphics, Projector projector) {
		int color = Modules.ANTI_VANISH.color();
		boolean boxes = Modules.ANTI_VANISH.showBoxes();
		boolean tracers = Modules.ANTI_VANISH.tracers();

		for (AABB box : Modules.ANTI_VANISH.boxes()) {
			if (boxes) {
				drawBox(graphics, projector, box, color, 2.0F);
			}
			if (tracers) {
				drawTracer(graphics, projector, box, color, 2.0F);
			}
		}
	}

	private static void drawBox(GuiGraphics graphics, Projector projector, AABB box, int color, float thickness) {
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
			return;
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
			return;
		}

		int x0 = clampX((int) bounds[0], projector.width());
		int x1 = clampX((int) bounds[2], projector.width());
		int y0 = clampY((int) bounds[1], projector.height());
		int y1 = clampY((int) bounds[3], projector.height());
		int width = x1 - x0;
		int height = y1 - y0;
		if (width < 1 || height < 1) {
			return;
		}

		// A box right next to the camera can cover most of the view; keep its
		// outline but skip the translucent wash so it never tints the screen.
		long area = (long) width * (long) height;
		long screen = (long) projector.width() * (long) projector.height();
		if (screen <= 0 || area <= screen * 65L / 100L) {
			graphics.fill(x0, y0, x1, y1, withAlpha(color, 26));
		}
		graphics.renderOutline(x0, y0, width, height, withAlpha(color, 185));

		int arm = Math.max(3, Math.min(12, Math.min(width, height) / 3));
		int edge = Math.max(1, Math.round(thickness));
		int solid = withAlpha(color, 245);
		bracket(graphics, x0, y0, 1, 1, arm, edge, solid);
		bracket(graphics, x1, y0, -1, 1, arm, edge, solid);
		bracket(graphics, x0, y1, 1, -1, arm, edge, solid);
		bracket(graphics, x1, y1, -1, -1, arm, edge, solid);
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
		line(graphics, projector.width() * 0.5F, projector.height() * 0.5F,
				target[0], target[1], thickness, withAlpha(color, 235));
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
