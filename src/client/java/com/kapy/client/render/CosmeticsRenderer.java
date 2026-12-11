package com.kapy.client.render;

import com.kapy.Kapy;
import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.AuraStyle;
import com.kapy.client.module.modules.CosmeticsStyle;
import com.kapy.client.module.modules.CrownStyle;
import com.kapy.client.module.modules.HaloStyle;
import com.kapy.client.module.modules.OrbitStyle;
import com.kapy.client.module.modules.WingStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Cosmetics module.
 *
 * <p>Everything is procedural world geometry: bevelled halo bands, layered
 * feathers, faceted crown spikes and comet trails. The shapes are built around
 * each player and submitted through the same custom geometry path as the
 * aurora, with additive glow and a soft white core.</p>
 *
 * <p>Each cosmetic is authored in a body-space frame: the geometry is rotated
 * around its own anchor by the player's pose pitch, so swimming, crawling and
 * elytra flight keep hats on the head and wings on the back instead of leaving
 * everything standing upright. Head-mounted pieces are anchored to the eye
 * position, not the feet, which also seats the crown on the skull.</p>
 */
public final class CosmeticsRenderer {
	private static final float TAU = (float) (Math.PI * 2.0);
	private static final float PI = (float) Math.PI;
	private static final double OTHER_PLAYER_RANGE = 48.0;
	private static final double OTHER_PLAYER_RANGE_SQUARED = OTHER_PLAYER_RANGE * OTHER_PLAYER_RANGE;
	private static final int MAX_SUBJECTS = 9;
	private static final int WHITE = 0xFFFFFF;

	/** Set after a failed frame so a broken cosmetic can never crash the client. */
	private static volatile boolean disabled;

	// Body-space frame applied to every emitted vertex. When the pitch is zero
	// this is the identity and the primitives are untouched.
	private static float pivotX;
	private static float pivotY;
	private static float pivotZ;
	private static float axisX;
	private static float axisY;
	private static float axisZ;
	private static float rotationCos = 1.0F;
	private static float rotationSin = 0.0F;

	private CosmeticsRenderer() {
	}

	public static void render(WorldRenderContext context) {
		if (disabled || !Modules.COSMETICS.visible()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}

		Camera camera = minecraft.gameRenderer.getMainCamera();
		if (!camera.isInitialized()) {
			return;
		}

		PoseStack matrices = context.matrices();
		if (matrices == null) {
			return;
		}

		var queue = context.commandQueue();
		if (queue == null) {
			return;
		}

		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		List<Subject> subjects = subjects(minecraft, camera.position(), partialTick);
		if (subjects.isEmpty()) {
			return;
		}

		boolean animated = Modules.COSMETICS.animated();
		// Wrap the clock before narrowing it. A raw nanosecond clock loses
		// sub-frame precision once cast to float, which made slow glows step.
		double clock = (System.nanoTime() / 1_000_000_000.0) % 10_000.0;
		float time = animated ? (float) clock : 0.0F;
		float alpha = Modules.COSMETICS.brightness();
		if (animated) {
			alpha *= 0.93F + 0.07F * Mth.sin(time * 1.8F);
		}

		final float frameAlpha = alpha;
		final float frameTime = time;
		final int base = Modules.COSMETICS.color();
		Basis basis = cameraBasis(camera);
		if (basis == null) {
			return;
		}

		try {
			queue.submitCustomGeometry(matrices, RenderTypes.dragonRays(), (pose, vertices) -> {
				try {
					for (Subject subject : subjects) {
						renderSubject(pose, vertices, subject, base, frameAlpha, frameTime, basis);
					}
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
			Kapy.LOGGER.warn("Cosmetics rendering failed; disabling cosmetics for this session", exception);
		}
	}

	private static List<Subject> subjects(Minecraft minecraft, Vec3 camera, float partialTick) {
		List<Subject> subjects = new ArrayList<>();
		addSubject(subjects, minecraft.player, camera, partialTick, true, 1.0F);

		if (!Modules.COSMETICS.otherPlayers()) {
			return subjects;
		}

		// Pick the nearest players first before applying the cap, so a busy
		// lobby cannot fill the budget with distant cosmetics and drop the
		// players standing next to you.
		List<AbstractClientPlayer> candidates = new ArrayList<>();
		for (AbstractClientPlayer player : minecraft.level.players()) {
			if (player == minecraft.player) {
				continue;
			}
			if (player.distanceToSqr(minecraft.player) <= OTHER_PLAYER_RANGE_SQUARED) {
				candidates.add(player);
			}
		}
		if (candidates.size() > MAX_SUBJECTS - subjects.size()) {
			candidates.sort((first, second) -> Double.compare(
					first.distanceToSqr(minecraft.player), second.distanceToSqr(minecraft.player)));
		}

		for (AbstractClientPlayer player : candidates) {
			if (subjects.size() >= MAX_SUBJECTS) {
				break;
			}
			double distanceSquared = player.distanceToSqr(minecraft.player);
			float fade = (float) (1.0 - Math.sqrt(distanceSquared) / OTHER_PLAYER_RANGE);
			fade *= fade;
			if (fade < 0.02F) {
				continue;
			}
			addSubject(subjects, player, camera, partialTick, false, fade);
		}
		return subjects;
	}

	private static void addSubject(List<Subject> subjects, AbstractClientPlayer player, Vec3 camera,
			float partialTick, boolean self, float fade) {
		if (player == null || player.isSpectator() || player.isInvisible()) {
			return;
		}

		double x = Mth.lerp(partialTick, player.xOld, player.getX()) - camera.x;
		double y = Mth.lerp(partialTick, player.yOld, player.getY()) - camera.y;
		double z = Mth.lerp(partialTick, player.zOld, player.getZ()) - camera.z;
		float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);

		// The eye position already accounts for the current pose (standing,
		// sneaking, swimming, crawling), so it is the one stable head anchor.
		Vec3 eye = player.getEyePosition(partialTick);
		float eyeX = (float) (eye.x - camera.x);
		float eyeY = (float) (eye.y - camera.y);
		float eyeZ = (float) (eye.z - camera.z);

		Pose pose = player.getPose();
		float headPitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
		boolean horizontal = pose == Pose.SWIMMING || pose == Pose.FALL_FLYING;
		float pitch;
		if (pose == Pose.SWIMMING) {
			// The swim pose lays the whole body flat along the look direction.
			pitch = -90.0F;
		} else if (pose == Pose.FALL_FLYING) {
			// Elytra pitch follows the look: diving points the body down,
			// climbing points it up.
			pitch = -(90.0F + headPitch);
		} else if (player.isSprinting()) {
			// A small lean keeps pieces attached while sprinting.
			pitch = -6.0F;
		} else {
			pitch = 0.0F;
		}

		subjects.add(new Subject((float) x, (float) y, (float) z, yaw, pitch, player.getBbHeight(),
				eyeX, eyeY, eyeZ, horizontal, self, fade));
	}

	/**
	 * A camera-facing right/up pair for billboarded glints and gems.
	 */
	private static Basis cameraBasis(Camera camera) {
		Vector3fc source = camera.forwardVector();
		Vector3f forward = new Vector3f(source.x(), source.y(), source.z());
		if (forward.lengthSquared() < 1.0E-6F) {
			return null;
		}
		forward.normalize();

		Vector3f right = new Vector3f(forward).cross(0.0F, 1.0F, 0.0F);
		if (right.lengthSquared() < 1.0E-6F) {
			right.set(forward).cross(0.0F, 0.0F, 1.0F);
		}
		if (right.lengthSquared() < 1.0E-6F) {
			return null;
		}
		right.normalize();

		Vector3f up = new Vector3f(right).cross(forward).normalize();
		return new Basis(right, up);
	}

	private static void renderSubject(PoseStack.Pose pose, VertexConsumer vertices, Subject subject,
			int base, float alpha, float time, Basis basis) {
		CosmeticsStyle style = Modules.COSMETICS.style();
		float size = Modules.COSMETICS.size();
		boolean detailed = subject.self();
		int accent = accent(style, base);
		alpha *= subject.fade();

		switch (style) {
			case AURA -> aura(pose, vertices, subject, accent, alpha, time, size, basis, detailed);
			case HALO -> halo(pose, vertices, subject, accent, alpha, time, size, basis, detailed);
			case WINGS -> wings(pose, vertices, subject, accent, alpha, time, size, basis, detailed);
			case CROWN -> crown(pose, vertices, subject, accent, alpha, time, size, basis, detailed);
			case ORBIT -> orbit(pose, vertices, subject, accent, alpha, time, size, basis, detailed);
		}
		clearFrame();
	}

	// ---------------------------------------------------------------------
	// Body-space frame
	// ---------------------------------------------------------------------

	private static void setFrame(float px, float py, float pz, float yaw, float pitchDegrees) {
		pivotX = px;
		pivotY = py;
		pivotZ = pz;
		float yawRadians = (float) Math.toRadians(yaw);
		axisX = -Mth.cos(yawRadians);
		axisY = 0.0F;
		axisZ = -Mth.sin(yawRadians);

		if (Math.abs(pitchDegrees) < 0.01F) {
			rotationCos = 1.0F;
			rotationSin = 0.0F;
			return;
		}
		float radians = (float) Math.toRadians(pitchDegrees);
		rotationCos = Mth.cos(radians);
		rotationSin = Mth.sin(radians);
	}

	private static void clearFrame() {
		rotationCos = 1.0F;
		rotationSin = 0.0F;
	}

	// ---------------------------------------------------------------------
	// Styles
	// ---------------------------------------------------------------------

	/**
	 * A layered ground sigil plus body ribbons, comets and motes. The look
	 * selector changes the ring structure, palette and extra flourishes.
	 */
	private static void aura(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis, boolean detailed) {
		AuraStyle look = Modules.COSMETICS.auraStyle();
		if (subject.horizontal()) {
			// Lay the whole aura along the body instead of leaving it at the feet.
			subject = subject.relocated(subject.eyeX(), subject.eyeY(), subject.eyeZ());
		}
		float pivotY = subject.horizontal() ? subject.y() : subject.y() + subject.height() * 0.5F;
		setFrame(subject.x(), pivotY, subject.z(), subject.yaw(), subject.pitch());

		// Horizontal bodies (swim, crawl, elytra) get the sigil around the
		// torso instead of a ground plane under the feet.
		float groundY = subject.horizontal() ? pivotY : subject.y() + 0.035F;
		float speed = switch (look) {
			case CLASSIC -> 0.22F;
			case GLITCH -> 0.85F;
			case PRISM -> 0.40F;
			case INFERNO -> 0.30F;
		};
		float rotation = time * speed;
		int tint = switch (look) {
			case CLASSIC -> accent;
			case GLITCH -> mix(accent, 0xFFFF3355, 0.30F);
			case PRISM -> mix(accent, WHITE, 0.55F);
			case INFERNO -> mix(accent, 0xFFFF7A2A, 0.60F);
		};
		int segments = detailed ? 48 : 28;

		// Outer ground haze, then the crisp inner rings.
		ringRibbon(vertices, pose, subject.x(), groundY, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.63F * size, 0.95F * size,
				argb(tint, 0.05F * alpha), argb(tint, 0.0F), segments, rotation);
		ringRibbon(vertices, pose, subject.x(), groundY + 0.008F, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.66F * size, 0.72F * size,
				argb(mix(tint, WHITE, 0.35F), 0.30F * alpha), argb(tint, 0.03F * alpha),
				segments, -rotation * 0.7F);
		ringRibbon(vertices, pose, subject.x(), groundY + 0.006F, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.47F * size, 0.50F * size,
				argb(tint, 0.14F * alpha), argb(tint, 0.0F),
				detailed ? 36 : 24, rotation * 1.4F);

		if (look == AuraStyle.PRISM) {
			ringRibbon(vertices, pose, subject.x(), groundY + 0.010F, subject.z(),
					1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
					0.30F * size, 0.34F * size,
					argb(tint, 0.42F * alpha), argb(tint, 0.0F), detailed ? 24 : 16, -rotation * 2.1F);
		}

		// Rune ticks around the outer ring.
		if (look != AuraStyle.GLITCH) {
			int ticks = detailed ? 12 : 8;
			for (int tick = 0; tick < ticks; tick++) {
				float angle = rotation + tick * TAU / ticks;
				float cos = Mth.cos(angle);
				float sin = Mth.sin(angle);
				float tangentX = -sin * 0.008F * size;
				float tangentZ = cos * 0.008F * size;
				float innerX = subject.x() + cos * 0.77F * size;
				float innerZ = subject.z() + sin * 0.77F * size;
				float outerX = subject.x() + cos * 0.88F * size;
				float outerZ = subject.z() + sin * 0.88F * size;

				quad(vertices, pose,
						innerX - tangentX, groundY + 0.01F, innerZ - tangentZ, argb(tint, 0.18F * alpha),
						outerX - tangentX, groundY + 0.01F, outerZ - tangentZ, argb(tint, 0.02F * alpha),
						outerX + tangentX, groundY + 0.01F, outerZ + tangentZ, argb(tint, 0.02F * alpha),
						innerX + tangentX, groundY + 0.01F, innerZ + tangentZ, argb(tint, 0.18F * alpha));
			}
		}

		// Counter-rotating ribbons wrapping the body.
		int helixSegments = detailed ? 34 : 20;
		int ribbons = switch (look) {
			case CLASSIC -> 2;
			case GLITCH -> 1;
			case PRISM -> 3;
			case INFERNO -> 2;
		};
		float helixBase = subject.y() + 0.15F * size;
		float helixHeight = subject.height() * 0.82F;
		float helixRadius = 0.49F * size;
		for (int ribbon = 0; ribbon < ribbons; ribbon++) {
			float direction = ribbon % 2 == 0 ? 1.0F : -1.0F;
			helixRibbon(vertices, pose, subject.x(), subject.z(),
					helixBase + ribbon * 0.08F * size,
					helixHeight * (1.0F - ribbon * 0.10F),
					helixRadius + ribbon * 0.06F * size,
					time * (0.16F + ribbon * 0.04F) * direction,
					ribbon * (TAU / ribbons),
					0.018F * size,
					argb(tint, (0.16F - ribbon * 0.03F) * alpha),
					argb(tint, 0.015F * alpha),
					helixSegments);
		}

		// Comet trails orbit the body at different heights.
		int comets = switch (look) {
			case CLASSIC -> detailed ? 3 : 2;
			case GLITCH -> 2;
			case PRISM -> 4;
			case INFERNO -> 5;
		};
		int trailSegments = detailed ? 8 : 5;
		for (int comet = 0; comet < comets; comet++) {
			float radius = (0.54F + comet * 0.11F) * size;
			float height = subject.y() + (0.38F + comet * 0.43F) * size;
			float angle = time * (0.66F + comet * 0.15F) + comet * 2.1F;
			comet(vertices, pose, subject.x(), subject.z(), height, radius, angle,
					0.035F * size, tint, alpha, basis, trailSegments);
		}

		// Rising motes, each a tiny layered glow rather than a hard dot.
		int motes = switch (look) {
			case CLASSIC -> detailed ? 7 : 4;
			case GLITCH -> detailed ? 4 : 2;
			case PRISM -> detailed ? 6 : 3;
			case INFERNO -> detailed ? 10 : 5;
		};
		for (int mote = 0; mote < motes; mote++) {
			float angle = time * 0.17F + mote * TAU / motes;
			float cycle = 0.5F + 0.5F * Mth.sin(time * 0.72F + mote * 1.3F);
			float height = (0.18F + 1.42F * cycle) * size;
			float radius = (0.42F + 0.08F * Mth.sin(time * 0.8F + mote)) * size;
			float px = subject.x() + Mth.cos(angle) * radius;
			float pz = subject.z() + Mth.sin(angle) * radius;
			float py = subject.y() + height;
			float twinkle = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 2.2F + mote * 1.7F));

			orb(vertices, pose, px, py, pz, 0.016F * size, tint, alpha * 0.55F * twinkle, basis);
		}

		switch (look) {
			case GLITCH -> {
				// Flickering horizontal slices, like a corrupted hologram.
				for (int bar = 0; bar < (detailed ? 8 : 5); bar++) {
					float flicker = Mth.sin(time * 9.0F + bar * 2.7F);
					if (flicker < 0.1F) {
						continue;
					}
					float angle = bar * TAU / 8.0F + time * 0.6F;
					float barY = subject.y() + (0.35F + 0.9F * ((bar * 0.37F) % 1.0F)) * size;
					float width = (0.08F + 0.10F * flicker) * size;
					float px = subject.x() + Mth.cos(angle) * 0.5F * size;
					float pz = subject.z() + Mth.sin(angle) * 0.5F * size;
					quad(vertices, pose,
							px, barY, pz, argb(tint, 0.30F * alpha * flicker),
							px + width, barY, pz, argb(0xFF3355, 0.06F * alpha * flicker),
							px + width, barY + 0.02F, pz + 0.01F, argb(0xFF3355, 0.06F * alpha * flicker),
							px, barY + 0.02F, pz + 0.01F, argb(tint, 0.30F * alpha * flicker));
				}
			}
			case PRISM -> {
				for (int shardIndex = 0; shardIndex < (detailed ? 6 : 3); shardIndex++) {
					float angle = time * 0.9F + shardIndex * TAU / 6.0F;
					float shardY = subject.y() + (0.4F + shardIndex % 2 * 0.5F) * size;
					float px = subject.x() + Mth.cos(angle) * 0.55F * size;
					float pz = subject.z() + Mth.sin(angle) * 0.55F * size;
					shard(vertices, pose, px, shardY, pz, 0.012F * size, 0.05F * size, basis,
							argb(tint, 0.5F * alpha), argb(tint, 0.05F * alpha));
				}
			}
			case INFERNO -> {
				for (int ember = 0; ember < (detailed ? 12 : 6); ember++) {
					float cycle = (time * 0.45F + ember * 0.37F) % 1.0F;
					float angle = ember * 2.4F + time * 0.3F;
					float px = subject.x() + Mth.cos(angle) * (0.35F + cycle * 0.3F) * size;
					float pz = subject.z() + Mth.sin(angle) * (0.35F + cycle * 0.3F) * size;
					float py = subject.y() + cycle * 1.5F * size;
					orb(vertices, pose, px, py, pz, 0.012F * size, mix(tint, WHITE, 0.4F),
							alpha * (1.0F - cycle) * 0.7F, basis);
				}
			}
			case CLASSIC -> {
			}
		}
	}

	/**
	 * A bevelled band around the head with variant-specific shards, horns or
	 * gems. Anchored to the eye position so it rides the skull in every pose.
	 */
	private static void halo(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis, boolean detailed) {
		HaloStyle look = Modules.COSMETICS.haloStyle();
		setFrame(subject.eyeX(), subject.eyeY(), subject.eyeZ(), subject.yaw(), subject.pitch());

		float yaw = (float) Math.toRadians(subject.yaw());
		float rightX = -Mth.cos(yaw);
		float rightZ = -Mth.sin(yaw);
		float backX = Mth.sin(yaw);
		float backZ = -Mth.cos(yaw);

		float lift = subject.horizontal() ? 0.10F : 0.24F;
		float y = subject.eyeY() + lift * size;
		float tilt = switch (look) {
			case SERAPH -> 0.30F;
			case DEMON -> 0.62F;
			case CRYSTAL -> 0.10F;
			case STELLAR -> 0.22F;
		};
		float rotation = time * switch (look) {
			case SERAPH -> 0.28F;
			case DEMON -> 0.46F;
			case CRYSTAL -> 0.16F;
			case STELLAR -> 0.34F;
		};
		float thickness = 0.032F * size * (look == HaloStyle.CRYSTAL ? 1.6F : 1.0F);
		int segments = detailed ? 48 : 28;
		int bandColor = switch (look) {
			case SERAPH -> accent;
			case DEMON -> mix(accent, 0xFFFF3B4A, 0.60F);
			case CRYSTAL -> mix(accent, 0xFFBFF4FF, 0.65F);
			case STELLAR -> mix(accent, 0xFFFFE9A8, 0.45F);
		};

		// Soft atmosphere around the metal band.
		ringRibbon(vertices, pose, subject.eyeX(), y, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.31F * size, 0.58F * size,
				argb(bandColor, 0.045F * alpha), argb(bandColor, 0.0F),
				segments, rotation);

		// Top and bottom faces of the band.
		ringRibbon(vertices, pose, subject.eyeX(), y + thickness * 0.5F, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.295F * size, 0.365F * size,
				argb(mix(bandColor, WHITE, 0.72F), 0.80F * alpha), argb(bandColor, 0.15F * alpha),
				segments, rotation);
		ringRibbon(vertices, pose, subject.eyeX(), y - thickness * 0.5F, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.295F * size, 0.365F * size,
				argb(bandColor, 0.10F * alpha), argb(bandColor, 0.0F),
				segments, rotation);

		// Outer and inner walls give the band a solid, rounded profile.
		ringWall(vertices, pose, subject.eyeX(), y, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.365F * size, thickness,
				argb(mix(bandColor, WHITE, 0.30F), 0.52F * alpha), argb(bandColor, 0.12F * alpha),
				segments, rotation);
		ringWall(vertices, pose, subject.eyeX(), y, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.295F * size, thickness,
				argb(bandColor, 0.16F * alpha), argb(bandColor, 0.02F * alpha),
				segments, rotation);

		// A fine white rim catches the light on the outside edge.
		ringRibbon(vertices, pose, subject.eyeX(), y + thickness * 0.55F, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.362F * size, 0.373F * size,
				argb(WHITE, 0.78F * alpha), argb(WHITE, 0.0F),
				segments, rotation);

		// A second, smaller ring floats inside the main halo.
		ringRibbon(vertices, pose, subject.eyeX(), y + 0.045F * size, subject.eyeZ(),
				rightX, rightZ, backX, backZ, tilt,
				0.16F * size, 0.19F * size,
				argb(mix(bandColor, WHITE, 0.90F), 0.65F * alpha), argb(bandColor, 0.0F),
				segments, rotation * 1.6F);

		// Orbiting shards, with a faint line behind each one.
		int shards = switch (look) {
			case SERAPH -> detailed ? 8 : 4;
			case DEMON -> detailed ? 5 : 3;
			case CRYSTAL -> detailed ? 10 : 5;
			case STELLAR -> detailed ? 14 : 7;
		};
		for (int shardIndex = 0; shardIndex < shards; shardIndex++) {
			float angle = rotation * 1.2F + shardIndex * TAU / shards;
			float radius = (0.40F + 0.025F * Mth.sin(shardIndex * 1.7F)) * size;
			float cos = Mth.cos(angle);
			float sin = Mth.sin(angle);
			float px = subject.eyeX() + (rightX * cos + backX * sin * Mth.cos(tilt)) * radius;
			float pz = subject.eyeZ() + (rightZ * cos + backZ * sin * Mth.cos(tilt)) * radius;
			float py = y + sin * Mth.sin(tilt) * radius;
			float twinkle = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 2.8F + shardIndex * 1.9F));
			float shardHeight = (0.026F + 0.016F * twinkle) * size;

			float previousCos = Mth.cos(angle - 0.07F);
			float previousSin = Mth.sin(angle - 0.07F);
			float previousX = subject.eyeX() + (rightX * previousCos + backX * previousSin * Mth.cos(tilt)) * radius;
			float previousZ = subject.eyeZ() + (rightZ * previousCos + backZ * previousSin * Mth.cos(tilt)) * radius;
			float previousY = y + previousSin * Mth.sin(tilt) * radius;
			line(vertices, pose, previousX, previousY, previousZ, px, py, pz,
					0.005F * size, argb(bandColor, 0.28F * alpha * twinkle), basis.right());
			shard(vertices, pose, px, py, pz, 0.007F * size, shardHeight, basis,
					argb(mix(bandColor, WHITE, 0.88F), 0.80F * alpha * twinkle),
					argb(bandColor, 0.10F * alpha));
		}

		// Two specular glints make the band read as polished rather than flat.
		for (int glint = 0; glint < 2; glint++) {
			float angle = rotation * 2.0F + glint * PI;
			float cos = Mth.cos(angle);
			float sin = Mth.sin(angle);
			float px = subject.eyeX() + (rightX * cos + backX * sin * Mth.cos(tilt)) * 0.365F * size;
			float pz = subject.eyeZ() + (rightZ * cos + backZ * sin * Mth.cos(tilt)) * 0.365F * size;
			float py = y + thickness * 0.5F + sin * Mth.sin(tilt) * 0.365F * size;
			shard(vertices, pose, px, py, pz, 0.010F * size, 0.028F * size, basis,
					argb(WHITE, 0.92F * alpha), argb(WHITE, 0.10F * alpha));
		}

		if (look == HaloStyle.DEMON) {
			// Two horns rising from the band.
			for (int horn = -1; horn <= 1; horn += 2) {
				float baseAngle = horn < 0 ? 0.35F : PI - 0.35F;
				float bx = subject.eyeX() + Mth.cos(baseAngle) * 0.30F * size;
				float bz = subject.eyeZ() + Mth.sin(baseAngle) * 0.30F * size;
				float tx = subject.eyeX() + Mth.cos(baseAngle) * 0.44F * size;
				float tz = subject.eyeZ() + Mth.sin(baseAngle) * 0.44F * size;
				triangle(vertices, pose,
						bx - 0.03F * size, y, bz, argb(bandColor, 0.65F * alpha),
						bx + 0.03F * size, y, bz, argb(bandColor, 0.25F * alpha),
						tx, y + 0.16F * size, tz, argb(bandColor, 0.0F));
			}
		} else if (look == HaloStyle.CRYSTAL) {
			for (int gem = 0; gem < (detailed ? 10 : 6); gem++) {
				float angle = rotation + gem * TAU / (detailed ? 10 : 6);
				float px = subject.eyeX() + Mth.cos(angle) * 0.33F * size;
				float pz = subject.eyeZ() + Mth.sin(angle) * 0.33F * size;
				shard(vertices, pose, px, y + 0.02F * size, pz, 0.010F * size, 0.035F * size, basis,
						argb(mix(bandColor, WHITE, 0.6F), 0.7F * alpha), argb(bandColor, 0.05F * alpha));
			}
		} else if (look == HaloStyle.STELLAR) {
			for (int spark = 0; spark < (detailed ? 10 : 5); spark++) {
				float angle = time * 0.5F + spark * TAU / (detailed ? 10 : 5);
				float px = subject.eyeX() + Mth.cos(angle) * 0.5F * size;
				float pz = subject.eyeZ() + Mth.sin(angle) * 0.5F * size;
				float py = y + Mth.sin(angle * 1.7F + time) * 0.10F * size;
				float twinkle = 0.5F + 0.5F * Mth.sin(time * 3.1F + spark);
				orb(vertices, pose, px, py, pz, 0.012F * size, bandColor, alpha * twinkle * 0.8F, basis);
			}
		}
	}

	/**
	 * Layered wings rooted at the upper back. The body frame keeps them on the
	 * spine while swimming or gliding, and the look selector changes span,
	 * feather count and silhouette.
	 */
	private static void wings(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis, boolean detailed) {
		WingStyle look = Modules.COSMETICS.wingStyle();
		if (subject.horizontal()) {
			subject = subject.relocated(subject.eyeX(), subject.eyeY(), subject.eyeZ());
		}
		float rootY = subject.horizontal() ? subject.y() - 0.08F * size
				: subject.y() + subject.height() * 0.78F;
		setFrame(subject.x(), rootY, subject.z(), subject.yaw(), subject.pitch());

		float yaw = (float) Math.toRadians(subject.yaw());
		float rightX = -Mth.cos(yaw);
		float rightZ = -Mth.sin(yaw);
		float backX = Mth.sin(yaw);
		float backZ = -Mth.cos(yaw);
		float flapSpeed = switch (look) {
			case SERAPHIM -> 1.45F;
			case PHOENIX -> 2.10F;
			case DRAGON -> 1.15F;
			case MOTH -> 1.00F;
		};
		float flapAmount = look == WingStyle.MOTH ? 0.012F : 0.022F;
		float flap = Mth.sin(time * flapSpeed) * flapAmount * size;

		int segments = detailed
				? switch (look) {
					case SERAPHIM -> 8;
					case PHOENIX -> 7;
					case DRAGON -> 6;
					case MOTH -> 6;
				}
				: 5;
		int feathers = detailed
				? switch (look) {
					case SERAPHIM -> 7;
					case PHOENIX -> 9;
					case DRAGON -> 4;
					case MOTH -> 5;
				}
				: switch (look) {
					case SERAPHIM -> 4;
					case PHOENIX -> 5;
					case DRAGON -> 3;
					case MOTH -> 3;
				};

		float span = switch (look) {
			case SERAPHIM -> 1.00F;
			case PHOENIX -> 1.14F;
			case DRAGON -> 0.96F;
			case MOTH -> 0.82F;
		};
		float arch = switch (look) {
			case SERAPHIM -> 1.00F;
			case PHOENIX -> 0.90F;
			case DRAGON -> 1.10F;
			case MOTH -> 0.62F;
		};
		int wingColor = switch (look) {
			case SERAPHIM -> accent;
			case PHOENIX -> mix(accent, 0xFFFF8A3C, 0.55F);
			case DRAGON -> mix(accent, 0xFF7A3CFF, 0.50F);
			case MOTH -> mix(accent, 0xFFFFE8C7, 0.45F);
		};

		for (int side = -1; side <= 1; side += 2) {
			float shoulderX = subject.x() + backX * 0.16F * size + rightX * side * 0.08F * size;
			float shoulderZ = subject.z() + backZ * 0.16F * size + rightZ * side * 0.08F * size;

			// Membrane: a wide upper edge and a dipped trailing edge.
			for (int segment = 0; segment < segments; segment++) {
				float u0 = segment / (float) segments;
				float u1 = (segment + 1) / (float) segments;
				float upperX0 = (0.08F + 1.02F * u0) * size * span;
				float upperY0 = (0.34F + 0.34F * Mth.sin(PI * u0 * 0.85F) + 0.10F * u0) * size * arch + flap;
				float upperZ0 = (0.16F + 0.10F * u0) * size;
				float upperX1 = (0.08F + 1.02F * u1) * size * span;
				float upperY1 = (0.34F + 0.34F * Mth.sin(PI * u1 * 0.85F) + 0.10F * u1) * size * arch + flap;
				float upperZ1 = (0.16F + 0.10F * u1) * size;
				float lowerX0 = (0.06F + 0.94F * u0) * size * span;
				float lowerY0 = (0.22F - 0.16F * Mth.sin(PI * u0) + 0.06F * u0) * size * arch + flap * 0.6F;
				float lowerZ0 = (0.15F + 0.05F * u0) * size;
				float lowerX1 = (0.06F + 0.94F * u1) * size * span;
				float lowerY1 = (0.22F - 0.16F * Mth.sin(PI * u1) + 0.06F * u1) * size * arch + flap * 0.6F;
				float lowerZ1 = (0.15F + 0.05F * u1) * size;

				float wxU0 = subject.x() + rightX * side * upperX0 + backX * upperZ0;
				float wyU0 = rootY + upperY0;
				float wzU0 = subject.z() + rightZ * side * upperX0 + backZ * upperZ0;
				float wxU1 = subject.x() + rightX * side * upperX1 + backX * upperZ1;
				float wyU1 = rootY + upperY1;
				float wzU1 = subject.z() + rightZ * side * upperX1 + backZ * upperZ1;
				float wxL0 = subject.x() + rightX * side * lowerX0 + backX * lowerZ0;
				float wyL0 = rootY + lowerY0;
				float wzL0 = subject.z() + rightZ * side * lowerX0 + backZ * lowerZ0;
				float wxL1 = subject.x() + rightX * side * lowerX1 + backX * lowerZ1;
				float wyL1 = rootY + lowerY1;
				float wzL1 = subject.z() + rightZ * side * lowerX1 + backZ * lowerZ1;

				int upperColor0 = argb(mix(wingColor, WHITE, 0.42F), (0.22F * (1.0F - u0) + 0.015F * u0) * alpha);
				int upperColor1 = argb(mix(wingColor, WHITE, 0.42F), (0.22F * (1.0F - u1) + 0.015F * u1) * alpha);
				int lowerColor0 = argb(wingColor, (0.075F * (1.0F - u0) + 0.005F * u0) * alpha);
				int lowerColor1 = argb(wingColor, (0.075F * (1.0F - u1) + 0.005F * u1) * alpha);

				quad(vertices, pose,
						wxU0, wyU0, wzU0, upperColor0,
						wxL0, wyL0, wzL0, lowerColor0,
						wxL1, wyL1, wzL1, lowerColor1,
						wxU1, wyU1, wzU1, upperColor1);

				// The leading edge is the brightest line on the wing.
				line(vertices, pose, wxU0, wyU0, wzU0, wxU1, wyU1, wzU1,
						0.009F * size, argb(mix(wingColor, WHITE, 0.65F), 0.55F * alpha), basis.right());

				if (look == WingStyle.DRAGON) {
					// Exposed ribs give the membrane a bat-like skeleton.
					line(vertices, pose, shoulderX, rootY + 0.30F * size, shoulderZ,
							wxL0, wyL0, wzL0, 0.006F * size,
							argb(mix(wingColor, WHITE, 0.45F), 0.40F * alpha), basis.right());
				}
			}

			// Feathers hang from the trailing edge and fade toward their tips.
			for (int feather = 0; feather < feathers; feather++) {
				float u = 0.14F + feather * (0.70F / Math.max(1, feathers - 1));
				float lowerX = (0.06F + 0.94F * u) * size * span;
				float lowerY = (0.22F - 0.16F * Mth.sin(PI * u) + 0.06F * u) * size * arch + flap * 0.6F;
				float lowerZ = (0.15F + 0.05F * u) * size;
				float rootX = subject.x() + rightX * side * lowerX + backX * lowerZ;
				float rootYFeather = rootY + lowerY;
				float rootZ = subject.z() + rightZ * side * lowerX + backZ * lowerZ;

				float dirX = rightX * side * (0.40F + 0.035F * feather);
				float dirY = -0.78F + 0.02F * feather;
				float dirZ = 0.16F;
				float inverse = 1.0F / (float) Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
				dirX *= inverse;
				dirY *= inverse;
				dirZ *= inverse;
				float length = (0.55F - 0.025F * feather) * size
						* (look == WingStyle.PHOENIX ? 1.18F : look == WingStyle.MOTH ? 0.72F : 1.0F);
				float tipX = rootX + dirX * length;
				float tipY = rootYFeather + dirY * length;
				float tipZ = rootZ + dirZ * length;

				// Width axis: the wing normal crossed with the feather direction.
				float perpX = -backZ * dirY;
				float perpY = backZ * dirX - backX * dirZ;
				float perpZ = backX * dirY;
				float perpLength = (float) Math.sqrt(perpX * perpX + perpY * perpY + perpZ * perpZ);
				if (perpLength > 1.0E-5F) {
					perpX /= perpLength;
					perpY /= perpLength;
					perpZ /= perpLength;
				} else {
					perpX = 0.0F;
					perpY = 0.0F;
					perpZ = 1.0F;
				}

				float width = (0.045F - 0.002F * feather) * size;
				float tipWidth = width * 0.14F;
				int rootColor = argb(mix(wingColor, WHITE, 0.35F), 0.38F * alpha);
				int tipColor = argb(wingColor, 0.0F);

				// Soft silhouette underneath.
				quad(vertices, pose,
						rootX + perpX * width * 2.0F, rootYFeather + perpY * width * 2.0F, rootZ + perpZ * width * 2.0F,
						argb(wingColor, 0.035F * alpha),
						rootX - perpX * width * 2.0F, rootYFeather - perpY * width * 2.0F, rootZ - perpZ * width * 2.0F,
						argb(wingColor, 0.035F * alpha),
						tipX - perpX * tipWidth * 2.0F, tipY - perpY * tipWidth * 2.0F, tipZ - perpZ * tipWidth * 2.0F,
						tipColor,
						tipX + perpX * tipWidth * 2.0F, tipY + perpY * tipWidth * 2.0F, tipZ + perpZ * tipWidth * 2.0F,
						tipColor);

				quad(vertices, pose,
						rootX + perpX * width, rootYFeather + perpY * width, rootZ + perpZ * width, rootColor,
						rootX - perpX * width, rootYFeather - perpY * width, rootZ - perpZ * width, rootColor,
						tipX - perpX * tipWidth, tipY - perpY * tipWidth, tipZ - perpZ * tipWidth, tipColor,
						tipX + perpX * tipWidth, tipY + perpY * tipWidth, tipZ + perpZ * tipWidth, tipColor);

				if (detailed || look == WingStyle.PHOENIX) {
					line(vertices, pose, rootX, rootYFeather, rootZ, tipX, tipY, tipZ,
							0.0045F * size, argb(mix(wingColor, WHITE, 0.75F), 0.32F * alpha), basis.right());
				}

				if (look == WingStyle.PHOENIX) {
					float flicker = 0.55F + 0.45F * Mth.sin(time * 4.0F + feather * 1.7F);
					orb(vertices, pose, tipX, tipY, tipZ, 0.014F * size,
							mix(wingColor, 0xFFFFD36A, 0.6F), alpha * flicker * 0.8F, basis);
				}
			}

			// A soft glow where the wings meet the back.
			orb(vertices, pose, shoulderX, rootY + 0.14F * size, shoulderZ,
					0.026F * size, wingColor, alpha * 0.55F, basis);

			if (look == WingStyle.MOTH) {
				// Antennae curl up from the shoulders.
				float antennaBaseX = subject.x() + backX * 0.05F * size + rightX * side * 0.05F * size;
				float antennaBaseZ = subject.z() + backZ * 0.05F * size + rightZ * side * 0.05F * size;
				line(vertices, pose, antennaBaseX, rootY + 0.40F * size, antennaBaseZ,
						antennaBaseX + rightX * side * 0.10F * size, rootY + 0.58F * size,
						antennaBaseZ + rightZ * side * 0.10F * size, 0.004F * size,
						argb(mix(wingColor, WHITE, 0.5F), 0.45F * alpha), basis.right());
				orb(vertices, pose, antennaBaseX + rightX * side * 0.10F * size, rootY + 0.58F * size,
						antennaBaseZ + rightZ * side * 0.10F * size, 0.010F * size, wingColor,
						alpha * 0.7F, basis);
			} else if (look == WingStyle.SERAPHIM) {
				for (int spark = 0; spark < 3; spark++) {
					float u = 0.25F + spark * 0.25F;
					float px = subject.x() + rightX * side * (0.08F + 1.02F * u) * size;
					float pz = subject.z() + rightZ * side * (0.08F + 1.02F * u) * size;
					float py = rootY + (0.34F + 0.30F * Mth.sin(PI * u)) * size;
					orb(vertices, pose, px, py, pz, 0.008F * size, mix(wingColor, WHITE, 0.7F),
							alpha * 0.4F, basis);
				}
			}
		}
	}

	/**
	 * A circlet seated on the skull, with variant-specific spikes and gems.
	 */
	private static void crown(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis, boolean detailed) {
		CrownStyle look = Modules.COSMETICS.crownStyle();
		setFrame(subject.eyeX(), subject.eyeY(), subject.eyeZ(), subject.yaw(), subject.pitch());

		// Seated just above the eyes instead of floating off the bounding box,
		// and it follows the head when the body is horizontal.
		float lift = subject.horizontal() ? 0.07F : 0.14F;
		float y = subject.eyeY() + lift * size;
		float radius = (look == CrownStyle.CRYSTAL ? 0.22F : 0.235F) * size;
		float thickness = (look == CrownStyle.CRYSTAL ? 0.05F : 0.04F) * size;
		float rotation = time * switch (look) {
			case REGAL -> 0.14F;
			case THORNED -> 0.30F;
			case CRYSTAL -> 0.10F;
		};
		int segments = detailed ? 32 : 20;
		int gold = switch (look) {
			case REGAL -> mix(accent, 0xFFFFD36A, 0.55F);
			case THORNED -> mix(accent, 0xFFFF6B4A, 0.55F);
			case CRYSTAL -> mix(accent, 0xFFBFF4FF, 0.60F);
		};
		int bright = mix(gold, WHITE, 0.70F);

		// Top, bottom and side surfaces of the metal band.
		ringRibbon(vertices, pose, subject.eyeX(), y + thickness * 0.5F, subject.eyeZ(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 0.93F, radius * 1.06F,
				argb(bright, 0.68F * alpha), argb(gold, 0.18F * alpha), segments, rotation);
		ringRibbon(vertices, pose, subject.eyeX(), y - thickness * 0.5F, subject.eyeZ(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 0.93F, radius * 1.06F,
				argb(gold, 0.12F * alpha), argb(gold, 0.0F), segments, rotation);
		ringWall(vertices, pose, subject.eyeX(), y, subject.eyeZ(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 1.06F, thickness,
				argb(gold, 0.42F * alpha), argb(gold, 0.08F * alpha), segments, rotation);
		ringWall(vertices, pose, subject.eyeX(), y, subject.eyeZ(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 0.93F, thickness,
				argb(gold, 0.12F * alpha), argb(gold, 0.0F), segments, rotation);

		// Gems set around the band.
		int gems = switch (look) {
			case REGAL -> detailed ? 8 : 4;
			case THORNED -> detailed ? 5 : 3;
			case CRYSTAL -> detailed ? 10 : 5;
		};
		for (int gem = 0; gem < gems; gem++) {
			float angle = rotation + gem * TAU / gems;
			float gx = subject.eyeX() + Mth.cos(angle) * radius * 1.01F;
			float gz = subject.eyeZ() + Mth.sin(angle) * radius * 1.01F;
			float gemAlpha = gem % 2 == 0 ? 0.80F : 0.46F;
			orb(vertices, pose, gx, y + thickness * 0.55F, gz, 0.018F * size,
					gem % 2 == 0 ? bright : gold, alpha * gemAlpha, basis);
		}

		// Faceted spikes, each with bright structural edges and a tip gem.
		int spikes = switch (look) {
			case REGAL -> 5;
			case THORNED -> 8;
			case CRYSTAL -> 5;
		};
		for (int spike = 0; spike < spikes; spike++) {
			float angle = rotation + spike * TAU / spikes;
			float cos = Mth.cos(angle);
			float sin = Mth.sin(angle);
			float centerX = subject.eyeX() + cos * radius;
			float centerZ = subject.eyeZ() + sin * radius;
			float tipRadius = radius + (look == CrownStyle.THORNED ? 0.10F : 0.045F) * size;
			float tipX = subject.eyeX() + cos * tipRadius;
			float tipZ = subject.eyeZ() + sin * tipRadius;
			float tipHeight = (look == CrownStyle.CRYSTAL ? 0.30F
					: look == CrownStyle.THORNED ? 0.17F : 0.21F)
					+ 0.025F * Mth.sin(time * 1.4F + spike);
			float tipY = y + tipHeight * size;

			float tangentX = -sin * 0.040F * size;
			float tangentZ = cos * 0.040F * size;
			float radialX = cos * 0.040F * size;
			float radialZ = sin * 0.040F * size;
			float baseY = y + 0.012F * size;

			float ax = centerX + tangentX + radialX;
			float az = centerZ + tangentZ + radialZ;
			float bx = centerX + tangentX - radialX;
			float bz = centerZ + tangentZ - radialZ;
			float cx = centerX - tangentX - radialX;
			float cz = centerZ - tangentZ - radialZ;
			float dx = centerX - tangentX + radialX;
			float dz = centerZ - tangentZ + radialZ;

			int baseColor = argb(gold, 0.48F * alpha);
			int tipColor = argb(bright, 0.80F * alpha);
			int edgeColor = argb(bright, 0.55F * alpha);
			int glow = argb(gold, 0.06F * alpha);

			triangle(vertices, pose, ax, baseY, az, glow, bx, baseY, bz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, bx, baseY, bz, glow, cx, baseY, cz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, cx, baseY, cz, glow, dx, baseY, dz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, dx, baseY, dz, glow, ax, baseY, az, glow, tipX, tipY, tipZ, glow);

			triangle(vertices, pose, ax, baseY, az, baseColor, bx, baseY, bz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, bx, baseY, bz, baseColor, cx, baseY, cz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, cx, baseY, cz, baseColor, dx, baseY, dz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, dx, baseY, dz, baseColor, ax, baseY, az, baseColor, tipX, tipY, tipZ, tipColor);

			line(vertices, pose, ax, baseY, az, tipX, tipY, tipZ, 0.006F * size, edgeColor, basis.right());
			line(vertices, pose, bx, baseY, bz, tipX, tipY, tipZ, 0.006F * size, edgeColor, basis.right());
			line(vertices, pose, cx, baseY, cz, tipX, tipY, tipZ, 0.006F * size, edgeColor, basis.right());
			line(vertices, pose, dx, baseY, dz, tipX, tipY, tipZ, 0.006F * size, edgeColor, basis.right());
			orb(vertices, pose, tipX, tipY, tipZ, 0.012F * size, bright, alpha * 0.60F, basis);
		}

		// A larger gem at the front of the circlet.
		float frontAngle = rotation;
		orb(vertices, pose,
				subject.eyeX() + Mth.cos(frontAngle) * radius * 1.01F,
				y + 0.035F * size,
				subject.eyeZ() + Mth.sin(frontAngle) * radius * 1.01F,
				0.028F * size, bright, alpha * 0.85F, basis);
	}

	/**
	 * Tilted orbits with a full path, a tapered comet arc and a layered planet
	 * glow. Variants swap planets for rune rings or a single long comet.
	 */
	private static void orbit(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis, boolean detailed) {
		OrbitStyle look = Modules.COSMETICS.orbitStyle();
		if (subject.horizontal()) {
			subject = subject.relocated(subject.eyeX(), subject.eyeY(), subject.eyeZ());
		}
		float centerY = subject.horizontal() ? subject.y() : subject.y() + subject.height() * 0.55F;
		setFrame(subject.x(), centerY, subject.z(), subject.yaw(), subject.pitch());

		int rings = look == OrbitStyle.PLANETS ? 3 : 1;
		int ringSegments = detailed ? 48 : 28;
		int trailSegments = detailed ? 14 : 7;

		for (int ring = 0; ring < rings; ring++) {
			float radius = (0.42F + ring * 0.095F) * size;
			float tilt = 0.55F + ring * 0.55F;
			float sinTilt = Mth.sin(tilt);
			float cosTilt = Mth.cos(tilt);
			int sign = ring % 2 == 0 ? 1 : -1;
			float spin = time * (0.62F + ring * 0.14F) * sign + ring * 2.1F;

			// Faint complete path.
			for (int segment = 0; segment < ringSegments; segment++) {
				float a0 = TAU * segment / ringSegments + time * 0.10F;
				float a1 = TAU * (segment + 1) / ringSegments + time * 0.10F;
				float x0 = subject.x() + Mth.cos(a0) * radius;
				float y0 = centerY + Mth.sin(a0) * radius * sinTilt;
				float z0 = subject.z() + Mth.sin(a0) * radius * cosTilt;
				float x1 = subject.x() + Mth.cos(a1) * radius;
				float y1 = centerY + Mth.sin(a1) * radius * sinTilt;
				float z1 = subject.z() + Mth.sin(a1) * radius * cosTilt;
				line(vertices, pose, x0, y0, z0, x1, y1, z1,
						0.007F * size, argb(accent, 0.075F * alpha), basis.right());
			}

			// The bright arc behind the planet is the comet tail.
			int trail = look == OrbitStyle.COMET ? trailSegments * 4 : trailSegments;
			for (int segment = 0; segment < trail; segment++) {
				float a0 = spin - sign * segment * 0.045F;
				float a1 = spin - sign * (segment + 1) * 0.045F;
				float fade = 1.0F - segment / (float) trail;
				float x0 = subject.x() + Mth.cos(a0) * radius;
				float y0 = centerY + Mth.sin(a0) * radius * sinTilt;
				float z0 = subject.z() + Mth.sin(a0) * radius * cosTilt;
				float x1 = subject.x() + Mth.cos(a1) * radius;
				float y1 = centerY + Mth.sin(a1) * radius * sinTilt;
				float z1 = subject.z() + Mth.sin(a1) * radius * cosTilt;
				int color = argb(mix(accent, WHITE, 0.65F), 0.34F * alpha * fade);
				line(vertices, pose, x0, y0, z0, x1, y1, z1,
						(0.004F + 0.006F * fade) * size, color, basis.right());
			}

			float px = subject.x() + Mth.cos(spin) * radius;
			float py = centerY + Mth.sin(spin) * radius * sinTilt;
			float pz = subject.z() + Mth.sin(spin) * radius * cosTilt;
			float orbSize = look == OrbitStyle.COMET ? 0.075F : 0.045F;
			orb(vertices, pose, px, py, pz, orbSize * size, accent, alpha, basis);

			if (look == OrbitStyle.RUNES) {
				for (int rune = 0; rune < (detailed ? 12 : 6); rune++) {
					float angle = time * 0.22F + rune * TAU / (detailed ? 12 : 6);
					float cos = Mth.cos(angle);
					float sin = Mth.sin(angle);
					float gx = subject.x() + cos * radius;
					float gy = centerY + sin * radius * sinTilt;
					float gz = subject.z() + sin * radius * cosTilt;
					float tx = -sin;
					float ty = cos * sinTilt;
					float tz = cos * cosTilt;
					int runeColor = argb(mix(accent, WHITE, 0.5F), 0.5F * alpha);
					line(vertices, pose, gx - tx * 0.035F * size, gy - ty * 0.035F * size,
							gz - tz * 0.035F * size, gx + tx * 0.035F * size,
							gy + ty * 0.035F * size, gz + tz * 0.035F * size,
							0.004F * size, runeColor, basis.right());
					line(vertices, pose, gx, gy, gz, gx, gy + 0.05F * size, gz,
							0.004F * size, runeColor, basis.right());
				}
			}
		}
	}

	// ---------------------------------------------------------------------
	// Shape helpers
	// ---------------------------------------------------------------------

	/**
	 * A vertical ribbon spiralling around the player's body.
	 */
	private static void helixRibbon(VertexConsumer vertices, PoseStack.Pose pose,
			float centerX, float centerZ, float baseY, float height, float radius,
			float phase, float extraPhase, float width, int bottomColor, int topColor, int segments) {
		for (int segment = 0; segment < segments; segment++) {
			float t0 = segment / (float) segments;
			float t1 = (segment + 1) / (float) segments;
			float a0 = phase + extraPhase + TAU * t0;
			float a1 = phase + extraPhase + TAU * t1;
			float y0 = baseY + height * t0;
			float y1 = baseY + height * t1;
			float x0 = centerX + Mth.cos(a0) * radius;
			float z0 = centerZ + Mth.sin(a0) * radius;
			float x1 = centerX + Mth.cos(a1) * radius;
			float z1 = centerZ + Mth.sin(a1) * radius;

			int c0 = mixAlpha(bottomColor, topColor, t0);
			int c1 = mixAlpha(bottomColor, topColor, t1);
			quad(vertices, pose,
					x0, y0 - width, z0, c0,
					x1, y1 - width, z1, c1,
					x1, y1 + width, z1, c1,
					x0, y0 + width, z0, c0);
		}
	}

	/**
	 * Draws a comet head plus a fading line trail along its orbit.
	 */
	private static void comet(VertexConsumer vertices, PoseStack.Pose pose,
			float centerX, float centerZ, float y, float radius, float angle,
			float orbSize, int accent, float alpha, Basis basis, int trailSegments) {
		float previousX = 0.0F;
		float previousY = 0.0F;
		float previousZ = 0.0F;
		for (int segment = 1; segment <= trailSegments; segment++) {
			float a = angle - segment * 0.060F;
			float fade = 1.0F - segment / (float) (trailSegments + 1);
			float x = centerX + Mth.cos(a) * radius;
			float z = centerZ + Mth.sin(a) * radius;
			float py = y + Mth.sin(a * 2.0F + segment * 0.20F) * 0.02F;

			if (segment > 1) {
				line(vertices, pose, previousX, previousY, previousZ, x, py, z,
						(0.004F + 0.007F * fade), argb(mix(accent, WHITE, 0.45F), 0.26F * alpha * fade),
						basis.right());
			}
			previousX = x;
			previousY = py;
			previousZ = z;
		}

		float headX = centerX + Mth.cos(angle) * radius;
		float headZ = centerZ + Mth.sin(angle) * radius;
		float headY = y + Mth.sin(angle * 2.0F) * 0.02F;
		orb(vertices, pose, headX, headY, headZ, orbSize, accent, alpha, basis);
	}

	/**
	 * A ribbon between two radii, optionally tilted out of the horizontal plane.
	 */
	private static void ringRibbon(VertexConsumer vertices, PoseStack.Pose pose,
			float centerX, float centerY, float centerZ,
			float rightX, float rightZ, float backX, float backZ, float tilt,
			float innerRadius, float outerRadius, int innerColor, int outerColor,
			int segments, float phase) {
		float cosTilt = Mth.cos(tilt);
		float sinTilt = Mth.sin(tilt);

		for (int segment = 0; segment < segments; segment++) {
			float a0 = phase + TAU * segment / segments;
			float a1 = phase + TAU * (segment + 1) / segments;
			float cos0 = Mth.cos(a0);
			float sin0 = Mth.sin(a0);
			float cos1 = Mth.cos(a1);
			float sin1 = Mth.sin(a1);

			float innerX0 = centerX + (rightX * cos0 + backX * sin0 * cosTilt) * innerRadius;
			float innerY0 = centerY + sin0 * sinTilt * innerRadius;
			float innerZ0 = centerZ + (rightZ * cos0 + backZ * sin0 * cosTilt) * innerRadius;
			float innerX1 = centerX + (rightX * cos1 + backX * sin1 * cosTilt) * innerRadius;
			float innerY1 = centerY + sin1 * sinTilt * innerRadius;
			float innerZ1 = centerZ + (rightZ * cos1 + backZ * sin1 * cosTilt) * innerRadius;
			float outerX0 = centerX + (rightX * cos0 + backX * sin0 * cosTilt) * outerRadius;
			float outerY0 = centerY + sin0 * sinTilt * outerRadius;
			float outerZ0 = centerZ + (rightZ * cos0 + backZ * sin0 * cosTilt) * outerRadius;
			float outerX1 = centerX + (rightX * cos1 + backX * sin1 * cosTilt) * outerRadius;
			float outerY1 = centerY + sin1 * sinTilt * outerRadius;
			float outerZ1 = centerZ + (rightZ * cos1 + backZ * sin1 * cosTilt) * outerRadius;

			quad(vertices, pose,
					innerX0, innerY0, innerZ0, innerColor,
					outerX0, outerY0, outerZ0, outerColor,
					outerX1, outerY1, outerZ1, outerColor,
					innerX1, innerY1, innerZ1, innerColor);
		}
	}

	/**
	 * The vertical side of a ring, used to give halos and crowns a solid edge.
	 */
	private static void ringWall(VertexConsumer vertices, PoseStack.Pose pose,
			float centerX, float centerY, float centerZ,
			float rightX, float rightZ, float backX, float backZ, float tilt,
			float radius, float thickness, int topColor, int bottomColor,
			int segments, float phase) {
		float cosTilt = Mth.cos(tilt);
		float sinTilt = Mth.sin(tilt);

		for (int segment = 0; segment < segments; segment++) {
			float a0 = phase + TAU * segment / segments;
			float a1 = phase + TAU * (segment + 1) / segments;
			float cos0 = Mth.cos(a0);
			float sin0 = Mth.sin(a0);
			float cos1 = Mth.cos(a1);
			float sin1 = Mth.sin(a1);

			float x0 = centerX + (rightX * cos0 + backX * sin0 * cosTilt) * radius;
			float y0 = centerY + sin0 * sinTilt * radius;
			float z0 = centerZ + (rightZ * cos0 + backZ * sin0 * cosTilt) * radius;
			float x1 = centerX + (rightX * cos1 + backX * sin1 * cosTilt) * radius;
			float y1 = centerY + sin1 * sinTilt * radius;
			float z1 = centerZ + (rightZ * cos1 + backZ * sin1 * cosTilt) * radius;

			quad(vertices, pose,
					x0, y0 - thickness * 0.5F, z0, bottomColor,
					x1, y1 - thickness * 0.5F, z1, bottomColor,
					x1, y1 + thickness * 0.5F, z1, topColor,
					x0, y0 + thickness * 0.5F, z0, topColor);
		}
	}

	private static void line(VertexConsumer vertices, PoseStack.Pose pose,
			float x0, float y0, float z0, float x1, float y1, float z1,
			float width, int color, Vector3f cameraRight) {
		float offsetX = cameraRight.x * width;
		float offsetY = cameraRight.y * width;
		float offsetZ = cameraRight.z * width;

		quad(vertices, pose,
				x0 - offsetX, y0 - offsetY, z0 - offsetZ, color,
				x0 + offsetX, y0 + offsetY, z0 + offsetZ, color,
				x1 + offsetX, y1 + offsetY, z1 + offsetZ, color,
				x1 - offsetX, y1 - offsetY, z1 - offsetZ, color);
	}

	/**
	 * A layered, camera-facing glow used for comets, gems and motes.
	 */
	private static void orb(VertexConsumer vertices, PoseStack.Pose pose,
			float x, float y, float z, float size, int accent, float alpha, Basis basis) {
		billboard(vertices, pose, x, y, z, size * 3.0F, size * 3.0F,
				argb(accent, 0.035F * alpha), argb(accent, 0.0F), basis);
		billboard(vertices, pose, x, y, z, size * 1.8F, size * 1.8F,
				argb(accent, 0.13F * alpha), argb(accent, 0.01F * alpha), basis);
		billboard(vertices, pose, x, y, z, size, size,
				argb(mix(accent, WHITE, 0.88F), 0.92F * alpha), argb(accent, 0.16F * alpha), basis);
	}

	/**
	 * A tall, narrow glint used for halo shards and specular highlights.
	 */
	private static void shard(VertexConsumer vertices, PoseStack.Pose pose,
			float x, float y, float z, float halfWidth, float halfHeight, Basis basis,
			int coreColor, int edgeColor) {
		billboard(vertices, pose, x, y, z, halfWidth * 2.2F, halfHeight * 1.8F,
				argb(edgeColor, 0.10F), argb(edgeColor, 0.0F), basis);
		billboard(vertices, pose, x, y, z, halfWidth, halfHeight, coreColor, edgeColor, basis);
	}

	private static void billboard(VertexConsumer vertices, PoseStack.Pose pose,
			float x, float y, float z, float halfWidth, float halfHeight,
			int coreColor, int edgeColor, Basis basis) {
		float upX = basis.up().x * halfHeight;
		float upY = basis.up().y * halfHeight;
		float upZ = basis.up().z * halfHeight;
		float rightX = basis.right().x * halfWidth;
		float rightY = basis.right().y * halfWidth;
		float rightZ = basis.right().z * halfWidth;

		quad(vertices, pose,
				x, y + upY, z + upZ, coreColor,
				x + rightX, y + rightY, z + rightZ, edgeColor,
				x, y - upY, z - upZ, coreColor,
				x - rightX, y - rightY, z - rightZ, edgeColor);
	}

	private static void quad(VertexConsumer vertices, PoseStack.Pose pose,
			float x0, float y0, float z0, int c0,
			float x1, float y1, float z1, int c1,
			float x2, float y2, float z2, int c2,
			float x3, float y3, float z3, int c3) {
		triangle(vertices, pose, x0, y0, z0, c0, x1, y1, z1, c1, x2, y2, z2, c2);
		triangle(vertices, pose, x0, y0, z0, c0, x2, y2, z2, c2, x3, y3, z3, c3);
	}

	private static void triangle(VertexConsumer vertices, PoseStack.Pose pose,
			float x0, float y0, float z0, int c0,
			float x1, float y1, float z1, int c1,
			float x2, float y2, float z2, int c2) {
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x1, y1, z1, c1);
		put(vertices, pose, x2, y2, z2, c2);

		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x2, y2, z2, c2);
		put(vertices, pose, x1, y1, z1, c1);
	}

	/**
	 * Emits one vertex, rotated into the current body frame first.
	 */
	private static void put(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z, int color) {
		if (rotationSin != 0.0F) {
			float vx = x - pivotX;
			float vy = y - pivotY;
			float vz = z - pivotZ;
			float dot = axisX * vx + axisY * vy + axisZ * vz;
			float crossX = axisY * vz - axisZ * vy;
			float crossY = axisZ * vx - axisX * vz;
			float crossZ = axisX * vy - axisY * vx;
			float inverse = 1.0F - rotationCos;

			x = pivotX + vx * rotationCos + crossX * rotationSin + axisX * dot * inverse;
			y = pivotY + vy * rotationCos + crossY * rotationSin + axisY * dot * inverse;
			z = pivotZ + vz * rotationCos + crossZ * rotationSin + axisZ * dot * inverse;
		}
		vertices.addVertex(pose, x, y, z).setColor(color);
	}

	private static int accent(CosmeticsStyle style, int base) {
		return switch (style) {
			case AURA -> mix(base, 0xFF5DFFD7, 0.22F);
			case HALO -> mix(base, 0xFFFFFFFF, 0.56F);
			case WINGS -> mix(base, 0xFFC7A6FF, 0.30F);
			case CROWN -> mix(base, 0xFFFFD66B, 0.58F);
			case ORBIT -> mix(base, 0xFF8FE7FF, 0.22F);
		};
	}

	private static int mixAlpha(int from, int to, float amount) {
		float t = Math.max(0.0F, Math.min(1.0F, amount));
		int alpha = Math.round(((from >>> 24) & 0xFF) + ((((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t));
		int red = Math.round(((from >>> 16) & 0xFF) + ((((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t));
		int green = Math.round(((from >>> 8) & 0xFF) + ((((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t));
		int blue = Math.round((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * t));
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	private static int mix(int from, int to, float amount) {
		float t = Math.max(0.0F, Math.min(1.0F, amount));
		int red = Math.round(((from >>> 16) & 0xFF) + ((((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t));
		int green = Math.round(((from >>> 8) & 0xFF) + ((((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t));
		int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (red << 16) | (green << 8) | blue;
	}

	private static int argb(int color, float alpha) {
		int value = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
		return (value << 24) | (color & 0xFFFFFF);
	}

	private record Subject(float x, float y, float z, float yaw, float pitch, float height,
			float eyeX, float eyeY, float eyeZ, boolean horizontal, boolean self, float fade) {
		private Subject relocated(float newX, float newY, float newZ) {
			return new Subject(newX, newY, newZ, this.yaw, this.pitch, this.height,
					this.eyeX, this.eyeY, this.eyeZ, this.horizontal, this.self, this.fade);
		}
	}

	private record Basis(Vector3f right, Vector3f up) {
	}
}
