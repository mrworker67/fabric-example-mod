package com.kapy.client.render;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.AntiVanishModule;
import com.kapy.client.module.modules.PlayerEspModule;
import com.kapy.client.module.modules.StorageEspModule;
import com.kapy.client.module.modules.SusChunkFinderModule;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ESP world geometry and its 2D labels.
 *
 * <p>Boxes, glows and tracers are submitted as vanilla gizmos from the level
 * render hook. The gizmo collector is already installed by Minecraft for the
 * frame, so the primitives share the world pass's real frustum, view matrix,
 * projection matrix and partial tick. Nothing here projects eight box corners
 * or rebuilds a view matrix from a look vector.</p>
 *
 * <p>The overlay pass draws only labels and health bars. It reuses the matrices
 * captured from {@code LevelRenderer.renderLevel} and scales the GUI pose by
 * {@code 1 / guiScale}, so text and bars use framebuffer pixels while still
 * being ordinary 2D GUI draws.</p>
 */
public final class EspRenderer {
	private static final int KIND_STORAGE = 0;
	private static final int KIND_PLAYER = 1;
	private static final int KIND_VANISH = 2;
	private static final int KIND_SUS_CHUNK = 3;
	private static final int KIND_SUS_CLUSTER = 4;

	private static final float BASE_STROKE_PIXELS = 1.5F;
	private static final float GLOW_SCALE = 3.0F;
	private static final float GLOW_ALPHA = 0.18F;
	private static final float MIN_ALPHA = 0.02F;
	private static final long FADE_NANOS = 150_000_000L;
	private static final int MAX_DISTANCE_TEXT = 1024;

	private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
	private static final Map<UUID, Target> PLAYER_TARGETS = new HashMap<>();
	private static final Long2IntOpenHashMap STORAGE_TARGETS = new Long2IntOpenHashMap();
	private static final Long2IntOpenHashMap VANISH_TARGETS = new Long2IntOpenHashMap();
	private static final Long2IntOpenHashMap SUS_CHUNK_TARGETS = new Long2IntOpenHashMap();
	private static final Long2IntOpenHashMap SUS_CLUSTER_TARGETS = new Long2IntOpenHashMap();
	private static final String[] DISTANCE_TEXT = new String[MAX_DISTANCE_TEXT];

	private static Target[] targets = new Target[256];
	private static int targetCount;
	private static final IntArrayList FREE_TARGET_SLOTS = new IntArrayList();
	private static ClientLevel lastLevel;

	private static Matrix4f viewMatrix;
	private static Matrix4f projectionMatrix;
	private static Camera camera;
	private static int frameWidth;
	private static int frameHeight;
	private static double cameraX;
	private static double cameraY;
	private static double cameraZ;
	private static float forwardX;
	private static float forwardY;
	private static float forwardZ;
	private static float framePartialTick;
	private static long frameId;
	private static long frameNow;
	private static boolean frameReady;
	private static Vec3 tracerStart;
	private static float projectedX;
	private static float projectedY;

	private EspRenderer() {
	}

	/**
	 * Captures the exact matrices the level is about to render with. This runs at
	 * the head of {@code LevelRenderer.renderLevel}, before the frame's gizmos are
	 * finalized.
	 */
	public static void beginWorldFrame(Matrix4f view, Matrix4f projection, Camera mainCamera) {
		if (view == null || projection == null || mainCamera == null) {
			frameReady = false;
			return;
		}

		viewMatrix = view;
		projectionMatrix = projection;
		camera = mainCamera;
		VIEW_PROJECTION.set(projection).mul(view);

		Minecraft minecraft = Minecraft.getInstance();
		frameWidth = minecraft.getWindow().getWidth();
		frameHeight = minecraft.getWindow().getHeight();
		frameId++;
		frameReady = frameWidth > 0 && frameHeight > 0;
	}

	/**
	 * Submits all world-space ESP primitives into the same per-frame gizmo
	 * collector that vanilla is using. Called immediately after
	 * {@code DebugRenderer.emitGizmos}, inside {@code LevelRenderer.renderLevel}.
	 */
	public static void renderWorld(Frustum frustum, double camX, double camY, double camZ, float partialTick) {
		if (!frameReady || frustum == null || camera == null || viewMatrix == null || projectionMatrix == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != lastLevel) {
			reset(minecraft.level);
		}

		cameraX = camX;
		cameraY = camY;
		cameraZ = camZ;
		framePartialTick = partialTick;
		frameNow = System.nanoTime();

		Vector3fc look = camera.forwardVector();
		forwardX = look.x();
		forwardY = look.y();
		forwardZ = look.z();
		tracerStart = new Vec3(
				camX + look.x() * 0.75,
				camY + look.y() * 0.75,
				camZ + look.z() * 0.75);

		if (minecraft.level != null && minecraft.player != null) {
			updatePlayers(minecraft, frustum);
			updateStorage(frustum);
			updateVanish(frustum);
			updateSusChunks(frustum);
		}

		finishFrame(frustum, frameNow);
	}

	/**
	 * Draws only 2D labels and health bars. The GUI pose is temporarily scaled
	 * into framebuffer pixels, so projected coordinates are not rounded until the
	 * final draw call.
	 */
	public static void renderOverlay(GuiGraphics graphics) {
		if (!frameReady || viewMatrix == null || projectionMatrix == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.options.hideGui || minecraft.level == null || minecraft.player == null
				|| frameWidth <= 0 || frameHeight <= 0) {
			return;
		}

		int guiScale = Math.max(1, minecraft.getWindow().getGuiScale());
		Font font = minecraft.font;
		graphics.pose().pushMatrix();
		graphics.pose().scale(1.0F / guiScale, 1.0F / guiScale);

		for (int index = 0; index < targetCount; index++) {
			Target target = targets[index];
			if (target == null || target.box == null || target.alpha < MIN_ALPHA) {
				continue;
			}
			if (!target.labelVisible && target.health < 0.0F) {
				continue;
			}

			AABB box = target.box;
			double anchorX = (box.minX + box.maxX) * 0.5;
			double anchorY = box.maxY + (target.kind == KIND_PLAYER ? 0.18 : 0.12);
			double anchorZ = (box.minZ + box.maxZ) * 0.5;
			if (!project(anchorX, anchorY, anchorZ)) {
				continue;
			}
			if (projectedX < -96.0F || projectedX > frameWidth + 96.0F
					|| projectedY < -64.0F || projectedY > frameHeight + 64.0F) {
				continue;
			}

			if (target.health >= 0.0F) {
				drawHealthBar(graphics, projectedX, projectedY, target.health, target.alpha);
			}
			if (target.labelVisible && target.labelLines != null) {
				drawSusLabel(graphics, font, projectedX, projectedY,
						target.labelLines, target.labelStyle, target.color,
						target.alpha * target.distanceAlpha);
			} else if (target.labelVisible && !target.label.isEmpty()) {
				if (target.kind == KIND_PLAYER) {
					drawPlayerTag(graphics, font, projectedX, projectedY,
							target.label, target.distanceText, target.color, target.alpha);
				} else {
					drawTag(graphics, font, projectedX, projectedY,
							target.label, target.color, target.alpha);
				}
			}
		}

		graphics.pose().popMatrix();

		// The scanner is a normal HUD widget, drawn in logical GUI pixels after
		// the ESP label pass has restored the GUI pose.
		Modules.SUS_CHUNK_FINDER.renderScanner(graphics, font,
				Math.max(1, frameWidth / guiScale), Math.max(1, frameHeight / guiScale));
	}

	private static void updatePlayers(Minecraft minecraft, Frustum frustum) {
		PlayerEspModule module = Modules.PLAYER_ESP;
		if (!module.isEnabled() || minecraft.level == null || minecraft.player == null) {
			return;
		}

		double maxDistance = module.maxDistance();
		double maxDistanceSquared = maxDistance * maxDistance;
		float fadeDuration = fadeDurationNanos(module.fadeSpeed());
		float strokeWidth = BASE_STROKE_PIXELS * module.thickness() / 2.0F;
		float tracerWidth = BASE_STROKE_PIXELS * module.tracerThickness() / 2.0F;
		var players = minecraft.level.players();

		for (int index = 0; index < players.size(); index++) {
			AbstractClientPlayer player = players.get(index);
			if (player == minecraft.player) {
				continue;
			}

			double x = Mth.lerp(framePartialTick, player.xOld, player.getX());
			double y = Mth.lerp(framePartialTick, player.yOld, player.getY());
			double z = Mth.lerp(framePartialTick, player.zOld, player.getZ());
			AABB bounds = player.getBoundingBox();
			double dx = x - player.getX();
			double dy = y - player.getY();
			double dz = z - player.getZ();
			AABB box = new AABB(
					bounds.minX + dx - 0.02, bounds.minY + dy - 0.02, bounds.minZ + dz - 0.02,
					bounds.maxX + dx + 0.02, bounds.maxY + dy + 0.02, bounds.maxZ + dz + 0.02);

			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSquared = squaredDistance(centerX, centerY, centerZ);
			if (distanceSquared > maxDistanceSquared || !frustum.isVisible(box) || !inFrontOfCamera(box)) {
				continue;
			}

			UUID id = player.getUUID();
			Target target = PLAYER_TARGETS.get(id);
			if (target == null) {
				target = allocateTarget();
				target.kind = KIND_PLAYER;
				target.playerId = id;
				PLAYER_TARGETS.put(id, target);
			}

			float health = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
			double distance = Math.sqrt(distanceSquared);
			float distanceScale = widthScale(distance);
			target.update(box, module.color(), player.getGameProfile().name(),
					true, true, module.tracers(), module.throughWalls(), module.glow(),
					module.fillAlpha(), strokeWidth * distanceScale, tracerWidth * distanceScale, health,
					distance, fadeDuration, frameId);
		}
	}

	private static void updateStorage(Frustum frustum) {
		StorageEspModule module = Modules.STORAGE_ESP;
		if (!module.isEnabled()) {
			return;
		}

		double maxDistance = module.maxDistance();
		double maxDistanceSquared = maxDistance * maxDistance;
		float fadeDuration = fadeDurationNanos(module.fadeSpeed());
		float strokeWidth = BASE_STROKE_PIXELS * module.thickness() / 2.0F;
		float tracerWidth = BASE_STROKE_PIXELS * module.tracerThickness() / 2.0F;
		var boxes = module.boxes();

		for (int index = 0; index < boxes.size(); index++) {
			StorageEspModule.Box storage = boxes.get(index);
			AABB box = storage.bounds();
			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSquared = squaredDistance(centerX, centerY, centerZ);
			if (distanceSquared > maxDistanceSquared || !frustum.isVisible(box) || !inFrontOfCamera(box)) {
				continue;
			}

			long key = blockKey(box);
			int slot = STORAGE_TARGETS.get(key);
			Target target;
			if (slot == 0) {
				target = allocateTarget();
				target.kind = KIND_STORAGE;
				STORAGE_TARGETS.put(key, target.slot);
			} else {
				target = targets[slot - 1];
			}

			double distance = Math.sqrt(distanceSquared);
			float distanceScale = widthScale(distance);
			target.update(box, storage.color(), storage.label(),
					true, true, module.tracers(), module.throughWalls(), module.glow(),
					module.fillAlpha(), strokeWidth * distanceScale, tracerWidth * distanceScale, -1.0F,
					distance, fadeDuration, frameId);
		}
	}

	private static void updateVanish(Frustum frustum) {
		AntiVanishModule module = Modules.ANTI_VANISH;
		if (!module.isEnabled() || (!module.showBoxes() && !module.tracers())) {
			return;
		}

		double maxDistance = module.maxDistance();
		double maxDistanceSquared = maxDistance * maxDistance;
		float fadeDuration = fadeDurationNanos(module.fadeSpeed());
		var boxes = module.boxes();
		boolean showBoxes = module.showBoxes();
		boolean tracers = module.tracers();

		for (int index = 0; index < boxes.size(); index++) {
			AABB box = boxes.get(index);
			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSquared = squaredDistance(centerX, centerY, centerZ);
			if (distanceSquared > maxDistanceSquared || !frustum.isVisible(box) || !inFrontOfCamera(box)) {
				continue;
			}

			long key = blockKey(box);
			int slot = VANISH_TARGETS.get(key);
			Target target;
			if (slot == 0) {
				target = allocateTarget();
				target.kind = KIND_VANISH;
				VANISH_TARGETS.put(key, target.slot);
			} else {
				target = targets[slot - 1];
			}

			double distance = Math.sqrt(distanceSquared);
			float distanceScale = widthScale(distance);
			target.update(box, module.color(), "VANISHED",
					showBoxes, showBoxes, tracers, module.throughWalls(), module.glow(),
					module.fillAlpha(), BASE_STROKE_PIXELS * distanceScale, BASE_STROKE_PIXELS * distanceScale, -1.0F,
					distance, fadeDuration, frameId);
		}
	}

	private static void updateSusChunks(Frustum frustum) {
		SusChunkFinderModule module = Modules.SUS_CHUNK_FINDER;
		if (!module.isEnabled()) {
			return;
		}

		double maxDistance = module.maxRenderDistance();
		double maxDistanceSquared = maxDistance * maxDistance;
		float fadeDuration = fadeDurationNanos(1.0F);

		List<SusChunkFinderModule.Chunk> chunks = module.chunks();
		for (int chunkIndex = 0; chunkIndex < chunks.size(); chunkIndex++) {
			SusChunkFinderModule.Chunk chunk = chunks.get(chunkIndex);
			AABB box = chunk.box();
			if (box == null) {
				continue;
			}
			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSquared = squaredDistance(centerX, centerY, centerZ);
			if (distanceSquared > maxDistanceSquared || !frustum.isVisible(box) || !inFrontOfCamera(box)) {
				continue;
			}

			int slot = SUS_CHUNK_TARGETS.get(chunk.key());
			Target target;
			if (slot == 0) {
				target = allocateTarget();
				target.kind = KIND_SUS_CHUNK;
				SUS_CHUNK_TARGETS.put(chunk.key(), target.slot);
			} else {
				target = targets[slot - 1];
			}

			double distance = Math.sqrt(distanceSquared);
			float stroke = BASE_STROKE_PIXELS * widthScale(distance);
			target.update(box, chunk.color(), "", false, true, false, true, true, 0.07F,
					stroke, stroke, -1.0F, distance, fadeDuration, frameId);
			target.setDistanceAlpha(distanceAlpha(module, distance));
		}

		List<SusChunkFinderModule.Cluster> clusters = module.clusters();
		for (int clusterIndex = 0; clusterIndex < clusters.size(); clusterIndex++) {
			SusChunkFinderModule.Cluster cluster = clusters.get(clusterIndex);
			AABB marker = cluster.marker();
			if (marker == null) {
				continue;
			}
			double centerX = (marker.minX + marker.maxX) * 0.5;
			double centerY = (marker.minY + marker.maxY) * 0.5;
			double centerZ = (marker.minZ + marker.maxZ) * 0.5;
			double distanceSquared = squaredDistance(centerX, centerY, centerZ);
			if (distanceSquared > maxDistanceSquared || !frustum.isVisible(marker) || !inFrontOfCamera(marker)) {
				continue;
			}

			int slot = SUS_CLUSTER_TARGETS.get(cluster.id());
			Target target;
			if (slot == 0) {
				target = allocateTarget();
				target.kind = KIND_SUS_CLUSTER;
				SUS_CLUSTER_TARGETS.put(cluster.id(), target.slot);
			} else {
				target = targets[slot - 1];
			}

			double distance = Math.sqrt(distanceSquared);
			float stroke = BASE_STROKE_PIXELS * widthScale(distance);
			target.update(marker, SusChunkFinderModule.tierColor(cluster.percent()), "", true, false,
					module.tracers(), true, true,
					0.0F, stroke, stroke, -1.0F, distance, fadeDuration, frameId);
			target.setSusLabel(cluster.labelLines(),
					module.labelStyle() == SusChunkFinderModule.Style.LOGO ? 1 : 0);
			target.setTracerEnd(cluster.tracerEnd());
			target.setDistanceAlpha(distanceAlpha(module, distance));
		}
	}

	private static float distanceAlpha(SusChunkFinderModule module, double distance) {
		double start = module.fadeStartDistance();
		double end = module.maxRenderDistance();
		if (distance <= start || end <= start) {
			return 1.0F;
		}
		return (float) Math.max(0.0, Math.min(1.0, (end - distance) / (end - start)));
	}

	private static void finishFrame(Frustum frustum, long now) {
		for (int index = 0; index < targetCount; index++) {
			Target target = targets[index];
			if (target == null) {
				continue;
			}
			if (target.lastSeenFrame != frameId) {
				target.markHidden(now);
			}
			target.tick(now);
			if (target.box != null && target.alpha >= MIN_ALPHA && frustum.isVisible(target.box)
					&& inFrontOfCamera(target.box)) {
				submit(target);
			}
		}
		pruneTargets();
	}

	/**
	 * Releases faded targets and their map entries. Without this, every chunk or
	 * container ever seen would stay in the frame loop for the rest of the session.
	 */
	private static void pruneTargets() {
		PLAYER_TARGETS.entrySet().removeIf(entry -> isDeadTarget(entry.getValue()));
		STORAGE_TARGETS.long2IntEntrySet().removeIf(entry -> isDeadSlot(entry.getIntValue()));
		VANISH_TARGETS.long2IntEntrySet().removeIf(entry -> isDeadSlot(entry.getIntValue()));
		SUS_CHUNK_TARGETS.long2IntEntrySet().removeIf(entry -> isDeadSlot(entry.getIntValue()));
		SUS_CLUSTER_TARGETS.long2IntEntrySet().removeIf(entry -> isDeadSlot(entry.getIntValue()));

		for (int index = 0; index < targetCount; index++) {
			Target target = targets[index];
			if (isDeadTarget(target)) {
				targets[index] = null;
				FREE_TARGET_SLOTS.add(index);
			}
		}
	}

	private static boolean isDeadTarget(Target target) {
		return target != null && !target.visible && target.alpha <= MIN_ALPHA;
	}

	private static boolean isDeadSlot(int slot) {
		if (slot <= 0 || slot > targetCount) {
			return true;
		}
		return targets[slot - 1] == null || isDeadTarget(targets[slot - 1]);
	}

	private static void submit(Target target) {
		int color = target.color & 0xFFFFFF;
		int colorAlpha = (target.color >>> 24) & 0xFF;
		int strokeAlpha = Math.round(colorAlpha * target.alpha * target.distanceAlpha);
		if (strokeAlpha <= 0) {
			return;
		}

		float width = Math.max(0.1F, target.strokeWidth);
		int stroke = withAlpha(color, strokeAlpha);

		// The wider, faint copy is submitted first so it sits underneath the core.
		if (target.showBox && target.glow) {
			int glowAlpha = Math.round(strokeAlpha * GLOW_ALPHA);
			if (glowAlpha > 0) {
				GizmoProperties glow = Gizmos.cuboid(target.box,
						GizmoStyle.stroke(withAlpha(color, glowAlpha), width * GLOW_SCALE));
				if (target.throughWalls) {
					glow.setAlwaysOnTop();
				}
			}
		}

		if (target.showBox) {
			int fillAlpha = Math.round(strokeAlpha * target.fillAlpha);
			GizmoStyle style = fillAlpha > 0
					? GizmoStyle.strokeAndFill(stroke, width, withAlpha(color, fillAlpha))
					: GizmoStyle.stroke(stroke, width);
			GizmoProperties box = Gizmos.cuboid(target.box, style);
			if (target.throughWalls) {
				box.setAlwaysOnTop();
			}
		}

		if (target.tracers) {
			submitTracer(target, color, strokeAlpha);
		}
	}

	private static void submitTracer(Target target, int color, int strokeAlpha) {
		Vec3 end = target.tracerEnd;
		if (end == null) {
			AABB box = target.box;
			end = new Vec3(
					(box.minX + box.maxX) * 0.5,
					(box.minY + box.maxY) * 0.5,
					(box.minZ + box.maxZ) * 0.5);
		}
		float width = Math.max(0.1F, target.tracerWidth);

		if (target.glow) {
			int glowAlpha = Math.round(strokeAlpha * GLOW_ALPHA);
			if (glowAlpha > 0) {
				GizmoProperties glow = Gizmos.line(tracerStart, end,
						withAlpha(color, glowAlpha), width * GLOW_SCALE);
				if (target.throughWalls) {
					glow.setAlwaysOnTop();
				}
			}
		}

		GizmoProperties line = Gizmos.line(tracerStart, end, withAlpha(color, strokeAlpha), width);
		if (target.throughWalls) {
			line.setAlwaysOnTop();
		}
	}

	private static Target allocateTarget() {
		if (!FREE_TARGET_SLOTS.isEmpty()) {
			int index = FREE_TARGET_SLOTS.removeInt(FREE_TARGET_SLOTS.size() - 1);
			Target target = new Target();
			target.slot = index + 1;
			targets[index] = target;
			return target;
		}
		if (targetCount == targets.length) {
			targets = Arrays.copyOf(targets, targets.length * 2);
		}
		Target target = new Target();
		target.slot = targetCount + 1;
		targets[targetCount] = target;
		targetCount++;
		return target;
	}

	private static void reset(ClientLevel level) {
		lastLevel = level;
		Arrays.fill(targets, 0, targetCount, null);
		targetCount = 0;
		PLAYER_TARGETS.clear();
		STORAGE_TARGETS.clear();
		VANISH_TARGETS.clear();
		SUS_CHUNK_TARGETS.clear();
		SUS_CLUSTER_TARGETS.clear();
		FREE_TARGET_SLOTS.clear();
	}

	private static long blockKey(AABB box) {
		return BlockPos.asLong(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ));
	}

	private static double squaredDistance(double x, double y, double z) {
		double dx = x - cameraX;
		double dy = y - cameraY;
		double dz = z - cameraZ;
		return dx * dx + dy * dy + dz * dz;
	}

	/**
	 * True only when the target's centre lies ahead of the camera. The frustum
	 * test alone still admits boxes that straddle the near plane, which used
	 * to draw boxes and tracers for things behind the player.
	 */
	private static boolean inFrontOfCamera(AABB box) {
		double centerX = (box.minX + box.maxX) * 0.5 - cameraX;
		double centerY = (box.minY + box.maxY) * 0.5 - cameraY;
		double centerZ = (box.minZ + box.maxZ) * 0.5 - cameraZ;
		return centerX * forwardX + centerY * forwardY + centerZ * forwardZ > 0.0;
	}

	private static float fadeDurationNanos(float fadeSpeed) {
		float speed = Math.max(0.01F, fadeSpeed);
		return FADE_NANOS / speed;
	}

	private static float widthScale(double distance) {
		return 1.0F - 0.3F * (float) Math.min(1.0, distance / 256.0);
	}

	private static String distanceText(int distance) {
		int index = Math.max(0, distance);
		if (index >= DISTANCE_TEXT.length) {
			return Integer.toString(index) + "m";
		}
		String text = DISTANCE_TEXT[index];
		if (text == null) {
			text = Integer.toString(index) + "m";
			DISTANCE_TEXT[index] = text;
		}
		return text;
	}

	private static boolean project(double x, double y, double z) {
		float dx = (float) (x - cameraX);
		float dy = (float) (y - cameraY);
		float dz = (float) (z - cameraZ);

		float clipX = VIEW_PROJECTION.m00() * dx + VIEW_PROJECTION.m10() * dy
				+ VIEW_PROJECTION.m20() * dz + VIEW_PROJECTION.m30();
		float clipY = VIEW_PROJECTION.m01() * dx + VIEW_PROJECTION.m11() * dy
				+ VIEW_PROJECTION.m21() * dz + VIEW_PROJECTION.m31();
		float clipW = VIEW_PROJECTION.m03() * dx + VIEW_PROJECTION.m13() * dy
				+ VIEW_PROJECTION.m23() * dz + VIEW_PROJECTION.m33();
		if (clipW <= 1.0E-4F) {
			return false;
		}

		float ndcX = clipX / clipW;
		float ndcY = clipY / clipW;
		if (!Float.isFinite(ndcX) || !Float.isFinite(ndcY)) {
			return false;
		}

		projectedX = (ndcX * 0.5F + 0.5F) * frameWidth;
		projectedY = (0.5F - ndcY * 0.5F) * frameHeight;
		return true;
	}

	private static void drawHealthBar(GuiGraphics graphics, float x, float y, float fraction, float alpha) {
		int height = 18;
		int left = Math.round(x) - 8;
		// Sit above the 12px player tag, which starts 15px above the anchor.
		int top = Math.round(y) - height - 21;
		if (left < 1) {
			left = 1;
		}
		if (top < 1) {
			top = 1;
		}
		if (left + 4 > frameWidth || top + height > frameHeight) {
			return;
		}

		int background = withAlpha(0x000000, Math.round(120.0F * alpha));
		int track = withAlpha(0x000000, Math.round(176.0F * alpha));
		graphics.fill(left - 1, top - 1, left + 4, top + height + 1, background);
		graphics.fill(left, top, left + 3, top + height, track);

		int filled = Math.round(height * clamp01(fraction));
		if (filled > 0) {
			int color = healthColor(fraction);
			graphics.fill(left, top + height - filled, left + 3, top + height,
					withAlpha(color, Math.round(255.0F * alpha)));
		}
	}

	private static void drawPlayerTag(GuiGraphics graphics, Font font, float x, float y,
			String name, String distance, int accent, float alpha) {
		if (name == null || name.isEmpty()) {
			return;
		}

		String suffix = distance == null ? "" : distance;
		int padding = 3;
		int nameWidth = font.width(name);
		int suffixWidth = font.width(suffix);
		int pillWidth = nameWidth + 4 + suffixWidth + padding * 2;
		int pillHeight = 12;
		int left = Math.round(x) - pillWidth / 2;
		int top = Math.round(y) - pillHeight - 3;
		if (top < 1) {
			top = Math.round(y) + 3;
		}
		left = Math.max(1, Math.min(frameWidth - pillWidth - 1, left));
		top = Math.max(1, Math.min(frameHeight - pillHeight - 1, top));
		if (pillWidth >= frameWidth) {
			return;
		}

		KapyTheme.roundedRect(graphics, left, top, pillWidth, pillHeight, 3,
				withAlpha(0x0A0A0E, Math.round(210.0F * alpha)));
		graphics.fill(left + 2, top, left + pillWidth - 2, top + 1,
				withAlpha(accent, Math.round(190.0F * alpha)));
		graphics.drawString(font, name, left + padding, top + 2,
				withAlpha(0xFFFFFF, Math.round(255.0F * alpha)), true);
		if (!suffix.isEmpty()) {
			graphics.drawString(font, suffix, left + padding + nameWidth + 4, top + 2,
					withAlpha(0xFFFFFF, Math.round(145.0F * alpha)), true);
		}
	}

	private static void drawSusLabel(GuiGraphics graphics, Font font, float x, float y,
			String[] lines, int style, int accent, float alpha) {
		if (lines == null || lines.length == 0 || alpha <= 0.02F) {
			return;
		}

		int padding = 4;
		int marker = style == 1 ? 7 : 0;
		int lineHeight = 10;
		int contentWidth = 0;
		for (String line : lines) {
			contentWidth = Math.max(contentWidth, font.width(line));
		}
		int width = contentWidth + padding * 2 + marker;
		int height = padding * 2 + 14 + (lines.length - 1) * lineHeight;
		int left = Math.round(x) - width / 2;
		int top = Math.round(y) - height - 3;
		if (top < 1) {
			top = Math.round(y) + 3;
		}
		left = Math.max(1, Math.min(frameWidth - width - 1, left));
		top = Math.max(1, Math.min(frameHeight - height - 1, top));
		if (width >= frameWidth) {
			return;
		}

		KapyTheme.roundedRect(graphics, left, top, width, height, 3,
				withAlpha(0x0A0A0E, Math.round(205.0F * alpha)));
		if (style == 1) {
			graphics.fill(left + 1, top + 3, left + 2, top + height - 3,
					withAlpha(accent, Math.round(180.0F * alpha)));
			KapyTheme.diamond(graphics, left + padding + 2, top + padding + 4, 6,
					withAlpha(accent, Math.round(230.0F * alpha)));
		} else {
			graphics.fill(left + 2, top, left + width - 2, top + 1,
					withAlpha(accent, Math.round(190.0F * alpha)));
		}

		int textX = left + padding + marker;
		graphics.drawString(font, lines[0], textX, top + padding,
				withAlpha(accent, Math.round(245.0F * alpha)), true);
		graphics.fill(textX, top + padding + 11, textX + contentWidth, top + padding + 12,
				withAlpha(0xFFFFFF, Math.round(34.0F * alpha)));
		for (int index = 1; index < lines.length; index++) {
			graphics.drawString(font, lines[index], textX,
					top + padding + 14 + (index - 1) * lineHeight,
					withAlpha(0xFFFFFF, Math.round(155.0F * alpha)), false);
		}
	}

	private static void drawTag(GuiGraphics graphics, Font font, float x, float y,
			String text, int accent, float alpha) {
		if (text == null || text.isEmpty()) {
			return;
		}

		int padding = 4;
		int pillWidth = font.width(text) + padding * 2;
		int pillHeight = 11;
		int left = Math.round(x) - pillWidth / 2;
		int top = Math.round(y) - pillHeight - 2;
		if (top < 1) {
			top = Math.round(y) + 2;
		}
		left = Math.max(1, Math.min(frameWidth - pillWidth - 1, left));
		top = Math.max(1, Math.min(frameHeight - pillHeight - 1, top));
		if (pillWidth >= frameWidth) {
			return;
		}

		KapyTheme.roundedRect(graphics, left, top, pillWidth, pillHeight, 3,
				withAlpha(0x0A0A0E, Math.round(184.0F * alpha)));
		graphics.fill(left + 2, top, left + pillWidth - 2, top + 1,
				withAlpha(accent, Math.round(175.0F * alpha)));
		graphics.drawString(font, text, left + padding, top + 2,
				withAlpha(0xFFFFFF, Math.round(230.0F * alpha)), true);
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

	private static int withAlpha(int color, int alpha) {
		int clamped = Math.max(0, Math.min(255, alpha));
		return (clamped << 24) | (color & 0xFFFFFF);
	}

	private static final class Target {
		private int slot;
		private int kind;
		private UUID playerId;
		private AABB box;
		private int color;
		private String label = "";
		private String[] labelLines;
		private int labelStyle;
		private Vec3 tracerEnd;
		private String distanceText = "";
		private boolean labelVisible;
		private boolean showBox;
		private boolean tracers;
		private boolean throughWalls;
		private boolean glow;
		private float fillAlpha;
		private float strokeWidth;
		private float tracerWidth;
		private float health = -1.0F;
		private float alpha;
		private float distanceAlpha = 1.0F;
		private boolean visible;
		private long lastSeenFrame;
		private long fadeStartNanos;
		private long fadeDurationNanos;
		private float fadeFrom;
		private float fadeTo;
		private int lastDistance = -1;

		private void update(AABB newBox, int newColor, String newLabel, boolean newLabelVisible,
				boolean newShowBox, boolean newTracers, boolean newThroughWalls, boolean newGlow, float newFillAlpha,
				float newStrokeWidth, float newTracerWidth, float newHealth, double distance,
				float newFadeDuration, long frame) {
			this.box = newBox;
			this.color = newColor;
			this.label = newLabel == null ? "" : newLabel;
			this.labelLines = null;
			this.labelStyle = 0;
			this.tracerEnd = null;
			this.distanceAlpha = 1.0F;
			this.labelVisible = newLabelVisible;
			this.showBox = newShowBox;
			this.tracers = newTracers;
			this.throughWalls = newThroughWalls;
			this.glow = newGlow;
			this.fillAlpha = clamp01(newFillAlpha);
			this.strokeWidth = newStrokeWidth;
			this.tracerWidth = newTracerWidth;
			this.health = newHealth;
			this.fadeDurationNanos = Math.max(1L, Math.round(newFadeDuration));
			this.lastSeenFrame = frame;
			this.markVisible(frameNow);

			int roundedDistance = Math.max(0, Math.round((float) distance));
			if (roundedDistance != this.lastDistance) {
				this.lastDistance = roundedDistance;
				this.distanceText = distanceText(roundedDistance);
			}
		}

		private void setSusLabel(String[] lines, int style) {
			this.labelLines = lines;
			this.labelStyle = style;
		}

		private void setTracerEnd(Vec3 end) {
			this.tracerEnd = end;
		}

		private void setDistanceAlpha(float alpha) {
			this.distanceAlpha = alpha;
		}

		private void markVisible(long now) {
			if (!this.visible) {
				this.visible = true;
				this.fadeStartNanos = now;
				this.fadeFrom = this.alpha;
				this.fadeTo = 1.0F;
			} else if (this.fadeTo < 1.0F) {
				this.fadeStartNanos = now;
				this.fadeFrom = this.alpha;
				this.fadeTo = 1.0F;
			}
		}

		private void markHidden(long now) {
			if (this.visible) {
				this.visible = false;
				this.fadeStartNanos = now;
				this.fadeFrom = this.alpha;
				this.fadeTo = 0.0F;
			}
		}

		private void tick(long now) {
			long duration = Math.max(1L, this.fadeDurationNanos);
			long elapsed = now - this.fadeStartNanos;
			float progress = elapsed <= 0L ? 0.0F : Math.min(1.0F, elapsed / (float) duration);
			float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
			this.alpha = this.fadeFrom + (this.fadeTo - this.fadeFrom) * eased;
			if (progress >= 1.0F) {
				this.alpha = this.fadeTo;
			}
		}
	}
}
