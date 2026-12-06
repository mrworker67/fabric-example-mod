package com.kapy.client.render;

import com.kapy.Kapy;
import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.CosmeticStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Cosmetic module's aura, halo, wings, crown and orbit.
 *
 * <p>The geometry is built around each player in camera-relative space and
 * submitted through the same custom-geometry path as the aurora. It is a stack
 * of translucent, additive ribbons and billboarded sparks rather than a texture,
 * so the look stays crisp while moving and needs no extra assets.</p>
 */
public final class CosmeticRenderer {
	private static final float TAU = (float) (Math.PI * 2.0);
	private static final double OTHER_PLAYER_RANGE = 64.0;
	private static final double OTHER_PLAYER_RANGE_SQUARED = OTHER_PLAYER_RANGE * OTHER_PLAYER_RANGE;
	private static final int MAX_SUBJECTS = 13;

	/** Set after a failed frame so a broken cosmetic can never crash the client. */
	private static volatile boolean disabled;

	private CosmeticRenderer() {
	}

	public static void render(WorldRenderContext context) {
		if (disabled || !Modules.COSMETIC.visible()) {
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

		// Wrap the animation clock before narrowing it to a float. The raw
		// nanosecond clock loses sub-frame precision once cast, which made slow
		// glows visibly step; ten thousand seconds still wraps only after hours.
		double clock = (System.nanoTime() / 1_000_000_000.0) % 10_000.0;
		float time = (float) (clock * Modules.COSMETIC.speed());
		float glowAlpha = Modules.COSMETIC.glow();
		if (Modules.COSMETIC.pulse()) {
			glowAlpha *= 0.86F + 0.14F * Mth.sin(time * 2.3F);
		}

		final float alpha = glowAlpha;
		final int base = Modules.COSMETIC.color();
		Basis basis = cameraBasis(camera);
		if (basis == null) {
			return;
		}

		try {
			queue.submitCustomGeometry(matrices, RenderTypes.dragonRays(), (pose, vertices) -> {
				try {
					for (Subject subject : subjects) {
						renderSubject(pose, vertices, subject, base, alpha, time, basis);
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
			Kapy.LOGGER.warn("Cosmetic rendering failed; disabling cosmetics for this session", exception);
		}
	}

	private static List<Subject> subjects(Minecraft minecraft, Vec3 camera, float partialTick) {
		List<Subject> subjects = new ArrayList<>();
		addSubject(subjects, minecraft.player, camera, partialTick);

		if (!Modules.COSMETIC.otherPlayers()) {
			return subjects;
		}

		for (AbstractClientPlayer player : minecraft.level.players()) {
			if (subjects.size() >= MAX_SUBJECTS) {
				break;
			}
			if (player == minecraft.player) {
				continue;
			}
			if (player.distanceToSqr(minecraft.player) > OTHER_PLAYER_RANGE_SQUARED) {
				continue;
			}
			addSubject(subjects, player, camera, partialTick);
		}
		return subjects;
	}

	private static void addSubject(List<Subject> subjects, AbstractClientPlayer player, Vec3 camera, float partialTick) {
		if (player == null || player.isSpectator() || player.isInvisible()) {
			return;
		}

		double x = Mth.lerp(partialTick, player.xOld, player.getX()) - camera.x;
		double y = Mth.lerp(partialTick, player.yOld, player.getY()) - camera.y;
		double z = Mth.lerp(partialTick, player.zOld, player.getZ()) - camera.z;
		float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
		subjects.add(new Subject((float) x, (float) y, (float) z, yaw, player.getBbHeight()));
	}

	/**
	 * A camera-facing right/up pair for billboarded sparks.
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
		CosmeticStyle style = Modules.COSMETIC.style();
		float size = Modules.COSMETIC.size();
		int accent = accent(style, base);

		switch (style) {
			case AURA -> aura(pose, vertices, subject, accent, alpha, time, size, basis);
			case HALO -> halo(pose, vertices, subject, accent, alpha, time, size, basis);
			case WINGS -> wings(pose, vertices, subject, accent, alpha, time, size, basis);
			case CROWN -> crown(pose, vertices, subject, accent, alpha, time, size, basis);
			case ORBIT -> orbit(pose, vertices, subject, accent, alpha, time, size, basis);
		}
	}

	/**
	 * A soft ring around the feet, a thin ring at the waist and three orbiting
	 * motes with short trails.
	 */
	private static void aura(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis) {
		float groundY = subject.y() + 0.04F;
		float rotation = time * 0.24F;

		ringRibbon(vertices, pose, subject.x(), groundY, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.52F * size, 0.84F * size,
				argb(accent, 0.08F * alpha), argb(accent, 0.0F),
				56, rotation);
		ringRibbon(vertices, pose, subject.x(), groundY + 0.01F, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.55F * size, 0.64F * size,
				argb(mix(accent, 0xFFFFFF, 0.25F), 0.32F * alpha), argb(accent, 0.04F * alpha),
				56, -rotation * 0.8F);

		float waistY = subject.y() + subject.height() * 0.62F;
		ringRibbon(vertices, pose, subject.x(), waistY, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				0.34F * size, 0.43F * size,
				argb(accent, 0.11F * alpha), argb(accent, 0.0F),
				40, time * 0.32F);

		int sparkGlow = argb(accent, 0.10F * alpha);
		for (int orb = 0; orb < 3; orb++) {
			float radius = (0.47F + orb * 0.09F) * size;
			float height = subject.y() + (0.35F + orb * 0.44F) * size;
			float angle = time * (0.76F + orb * 0.22F) + orb * 2.1F;

			for (int trail = 5; trail >= 0; trail--) {
				float trailAngle = angle - trail * 0.10F;
				float fade = 1.0F - trail / 6.0F;
				float px = subject.x() + Mth.cos(trailAngle) * radius;
				float pz = subject.z() + Mth.sin(trailAngle) * radius;
				float py = height + Mth.sin(time * 1.7F + orb + trail * 0.3F) * 0.025F;
				float sparkSize = (0.018F + 0.028F * fade) * size;
				int sparkCore = argb(mix(accent, 0xFFFFFF, 0.72F), 0.62F * alpha * fade);
				int sparkEdge = argb(accent, 0.08F * alpha * fade);

				diamond(vertices, pose, px, py, pz, sparkSize * 2.2F, basis.right(), basis.up(), sparkGlow, sparkGlow);
				diamond(vertices, pose, px, py, pz, sparkSize, basis.right(), basis.up(), sparkCore, sparkEdge);
			}
		}

		for (int mote = 0; mote < 8; mote++) {
			float angle = time * 0.18F + mote * TAU / 8.0F;
			float height = (0.20F + 1.45F * (0.5F + 0.5F * Mth.sin(time * 0.9F + mote * 1.25F))) * size;
			float radius = (0.40F + 0.10F * Mth.sin(time * 0.8F + mote)) * size;
			float px = subject.x() + Mth.cos(angle) * radius;
			float pz = subject.z() + Mth.sin(angle) * radius;
			float py = subject.y() + height;
			float twinkle = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 2.6F + mote * 1.7F));
			float moteSize = (0.012F + 0.008F * twinkle) * size;

			diamond(vertices, pose, px, py, pz, moteSize * 2.4F, basis.right(), basis.up(),
					argb(accent, 0.08F * alpha * twinkle), argb(accent, 0.0F));
			diamond(vertices, pose, px, py, pz, moteSize, basis.right(), basis.up(),
					argb(mix(accent, 0xFFFFFF, 0.75F), 0.45F * alpha * twinkle), argb(accent, 0.05F * alpha));
		}
	}

	/**
	 * A tilted halo ribbon with a bright inner edge and a sparkle orbit.
	 */
	private static void halo(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis) {
		float yaw = (float) Math.toRadians(subject.yaw());
		float rightX = -Mth.cos(yaw);
		float rightZ = -Mth.sin(yaw);
		float backX = Mth.sin(yaw);
		float backZ = -Mth.cos(yaw);

		float y = subject.y() + subject.height() + (0.22F + 0.025F * Mth.sin(time * 1.8F)) * size;
		float tilt = 0.28F;
		float rotation = time * 0.35F;

		int glow = argb(accent, 0.10F * alpha);
		int core = argb(mix(accent, 0xFFFFFF, 0.78F), 0.90F * alpha);
		int edge = argb(accent, 0.24F * alpha);

		ringRibbon(vertices, pose, subject.x(), y, subject.z(),
				rightX, rightZ, backX, backZ, tilt,
				0.29F * size, 0.47F * size, glow, glow, 48, rotation);
		ringRibbon(vertices, pose, subject.x(), y, subject.z(),
				rightX, rightZ, backX, backZ, tilt,
				0.30F * size, 0.345F * size, core, edge, 48, rotation);
		ringRibbon(vertices, pose, subject.x(), y, subject.z(),
				rightX, rightZ, backX, backZ, tilt,
				0.285F * size, 0.297F * size,
				argb(0xFFFFFF, 0.58F * alpha), argb(0xFFFFFF, 0.0F), 48, rotation);

		for (int spark = 0; spark < 6; spark++) {
			float angle = rotation * 1.3F + spark * TAU / 6.0F;
			float radius = 0.325F * size;
			float px = subject.x() + (rightX * Mth.cos(angle) + backX * Mth.sin(angle) * Mth.cos(tilt)) * radius;
			float pz = subject.z() + (rightZ * Mth.cos(angle) + backZ * Mth.sin(angle) * Mth.cos(tilt)) * radius;
			float py = y + Mth.sin(angle) * Mth.sin(tilt) * radius;
			float twinkle = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 3.3F + spark * 1.9F));
			float sparkleSize = (0.016F + 0.012F * twinkle) * size;

			diamond(vertices, pose, px, py, pz, sparkleSize * 2.5F, basis.right(), basis.up(),
					argb(accent, 0.09F * alpha * twinkle), argb(accent, 0.0F));
			diamond(vertices, pose, px, py, pz, sparkleSize, basis.right(), basis.up(),
					argb(mix(accent, 0xFFFFFF, 0.85F), 0.75F * alpha * twinkle), argb(accent, 0.08F * alpha));
		}
	}

	/**
	 * Five tapered feathers per side, with a faint glow silhouette and a bright
	 * leading edge.
	 */
	private static void wings(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis) {
		float yaw = (float) Math.toRadians(subject.yaw());
		float rightX = -Mth.cos(yaw);
		float rightZ = -Mth.sin(yaw);
		float backX = Mth.sin(yaw);
		float backZ = -Mth.cos(yaw);

		float rootY = subject.y() + subject.height() * 0.78F;
		float flap = Mth.sin(time * 1.45F) * 0.035F;
		int glow = argb(accent, 0.10F * alpha);
		int rootColor = argb(mix(accent, 0xFFFFFF, 0.30F), 0.72F * alpha);
		int tipColor = argb(accent, 0.08F * alpha);
		int highlight = argb(mix(accent, 0xFFFFFF, 0.82F), 0.46F * alpha);

		for (int side = -1; side <= 1; side += 2) {
			for (int feather = 0; feather < 5; feather++) {
				float angle = (float) Math.toRadians(20.0 + feather * 9.0) + flap;
				float length = (0.98F - feather * 0.11F) * size;
				float width = (0.085F - feather * 0.007F) * size;

				float rootX = subject.x() + rightX * side * 0.10F * size + backX * 0.16F * size;
				float rootZ = subject.z() + rightZ * side * 0.10F * size + backZ * 0.16F * size;
				float baseY = rootY + (0.03F + feather * 0.012F) * size;

				float dirX = rightX * side * Mth.cos(angle);
				float dirY = Mth.sin(angle);
				float dirZ = rightZ * side * Mth.cos(angle);
				float backDrift = (0.06F + feather * 0.012F) * size;

				float tipX = rootX + dirX * length + backX * backDrift;
				float tipY = baseY + dirY * length;
				float tipZ = rootZ + dirZ * length + backZ * backDrift;

				float perpX = -side * rightX * Mth.sin(angle);
				float perpY = Mth.cos(angle);
				float perpZ = -side * rightZ * Mth.sin(angle);

				float rootTopX = rootX + perpX * width;
				float rootTopY = baseY + perpY * width;
				float rootTopZ = rootZ + perpZ * width;
				float rootBottomX = rootX - perpX * width;
				float rootBottomY = baseY - perpY * width;
				float rootBottomZ = rootZ - perpZ * width;

				float tipWidth = width * 0.12F;
				float tipTopX = tipX + perpX * tipWidth;
				float tipTopY = tipY + perpY * tipWidth;
				float tipTopZ = tipZ + perpZ * tipWidth;
				float tipBottomX = tipX - perpX * tipWidth;
				float tipBottomY = tipY - perpY * tipWidth;
				float tipBottomZ = tipZ - perpZ * tipWidth;

				// A wider, dim copy underneath gives the feather a soft energy glow.
				quad(vertices, pose,
						rootX + perpX * width * 2.2F, baseY + perpY * width * 2.2F, rootZ + perpZ * width * 2.2F, glow,
						rootX - perpX * width * 2.2F, baseY - perpY * width * 2.2F, rootZ - perpZ * width * 2.2F, glow,
						tipX - perpX * tipWidth * 2.2F, tipY - perpY * tipWidth * 2.2F, tipZ - perpZ * tipWidth * 2.2F, glow,
						tipX + perpX * tipWidth * 2.2F, tipY + perpY * tipWidth * 2.2F, tipZ + perpZ * tipWidth * 2.2F, glow);

				quad(vertices, pose,
						rootTopX, rootTopY, rootTopZ, rootColor,
						rootBottomX, rootBottomY, rootBottomZ, rootColor,
						tipBottomX, tipBottomY, tipBottomZ, tipColor,
						tipTopX, tipTopY, tipTopZ, tipColor);

				line(vertices, pose, rootX, baseY, rootZ, tipX, tipY, tipZ,
						0.012F * size, highlight, basis.right());
			}
		}

		diamond(vertices, pose,
				subject.x() + backX * 0.22F * size, rootY + 0.06F * size, subject.z() + backZ * 0.22F * size,
				0.055F * size, basis.right(), basis.up(),
				argb(mix(accent, 0xFFFFFF, 0.85F), 0.65F * alpha), argb(accent, 0.10F * alpha));
	}

	/**
	 * A gold-accented circlet with five faceted floating spikes.
	 */
	private static void crown(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis) {
		float y = subject.y() + subject.height() + 0.08F * size;
		float radius = 0.23F * size;
		float rotation = time * 0.16F;
		int gold = mix(accent, 0xFFFFD36A, 0.45F);
		int glow = argb(gold, 0.10F * alpha);
		int baseColor = argb(gold, 0.82F * alpha);
		int tipColor = argb(mix(gold, 0xFFFFFF, 0.70F), 0.38F * alpha);

		ringRibbon(vertices, pose, subject.x(), y, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 0.95F, radius * 1.32F, glow, glow, 40, rotation);
		ringRibbon(vertices, pose, subject.x(), y, subject.z(),
				1.0F, 0.0F, 0.0F, 1.0F, 0.0F,
				radius * 0.94F, radius * 1.02F,
				baseColor, argb(gold, 0.15F * alpha), 40, rotation);

		for (int spike = 0; spike < 5; spike++) {
			float angle = rotation + spike * TAU / 5.0F;
			float cos = Mth.cos(angle);
			float sin = Mth.sin(angle);
			float centerX = subject.x() + cos * radius;
			float centerZ = subject.z() + sin * radius;
			float tipRadius = radius + 0.045F * size;
			float tipX = subject.x() + cos * tipRadius;
			float tipZ = subject.z() + sin * tipRadius;
			float tipY = y + (0.20F + 0.03F * Mth.sin(time * 1.7F + spike)) * size;

			float tangentX = -sin * 0.045F * size;
			float tangentZ = cos * 0.045F * size;
			float radialX = cos * 0.045F * size;
			float radialZ = sin * 0.045F * size;
			float baseY = y + 0.005F * size;

			float ax = centerX + tangentX + radialX;
			float az = centerZ + tangentZ + radialZ;
			float bx = centerX + tangentX - radialX;
			float bz = centerZ + tangentZ - radialZ;
			float cx = centerX - tangentX - radialX;
			float cz = centerZ - tangentZ - radialZ;
			float dx = centerX - tangentX + radialX;
			float dz = centerZ - tangentZ + radialZ;

			triangle(vertices, pose, ax, baseY, az, glow, bx, baseY, bz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, bx, baseY, bz, glow, cx, baseY, cz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, cx, baseY, cz, glow, dx, baseY, dz, glow, tipX, tipY, tipZ, glow);
			triangle(vertices, pose, dx, baseY, dz, glow, ax, baseY, az, glow, tipX, tipY, tipZ, glow);

			triangle(vertices, pose, ax, baseY, az, baseColor, bx, baseY, bz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, bx, baseY, bz, baseColor, cx, baseY, cz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, cx, baseY, cz, baseColor, dx, baseY, dz, baseColor, tipX, tipY, tipZ, tipColor);
			triangle(vertices, pose, dx, baseY, dz, baseColor, ax, baseY, az, baseColor, tipX, tipY, tipZ, tipColor);
		}

		float gemAngle = rotation;
		float gemX = subject.x() + Mth.cos(gemAngle) * radius * 1.01F;
		float gemZ = subject.z() + Mth.sin(gemAngle) * radius * 1.01F;
		diamond(vertices, pose, gemX, y + 0.045F * size, gemZ, 0.045F * size,
				basis.right(), basis.up(),
				argb(0xFFFFFF, 0.80F * alpha), argb(gold, 0.10F * alpha));
	}

	/**
	 * Three tilted orbital rings with glowing sparks and short motion trails.
	 */
	private static void orbit(PoseStack.Pose pose, VertexConsumer vertices, Subject subject, int accent,
			float alpha, float time, float size, Basis basis) {
		float centerY = subject.y() + subject.height() * 0.55F;
		int orbitColor = argb(accent, 0.10F * alpha);
		int sparkGlow = argb(accent, 0.10F * alpha);

		for (int ring = 0; ring < 3; ring++) {
			float radius = (0.40F + ring * 0.095F) * size;
			float tilt = 0.55F + ring * 0.55F;
			float spin = time * (0.80F + ring * 0.12F);
			int sign = ring % 2 == 0 ? 1 : -1;

			for (int segment = 0; segment < 36; segment++) {
				float a0 = TAU * segment / 36.0F + spin * 0.15F;
				float a1 = TAU * (segment + 1) / 36.0F + spin * 0.15F;
				float[] p0 = orbitPoint(subject, centerY, radius, tilt, a0);
				float[] p1 = orbitPoint(subject, centerY, radius, tilt, a1);
				line(vertices, pose, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2],
						0.010F * size, orbitColor, basis.right());
			}

			float angle = time * (0.80F + ring * 0.18F) * sign + ring * 2.1F;
			for (int trail = 7; trail >= 0; trail--) {
				float a = angle - sign * trail * 0.055F;
				float[] point = orbitPoint(subject, centerY, radius, tilt, a);
				float fade = 1.0F - trail / 8.0F;
				float sparkSize = (0.018F + 0.038F * fade) * size;
				int core = argb(mix(accent, 0xFFFFFF, 0.78F), 0.72F * alpha * fade);
				int edge = argb(accent, 0.07F * alpha * fade);

				diamond(vertices, pose, point[0], point[1], point[2], sparkSize * 2.3F,
						basis.right(), basis.up(), sparkGlow, sparkGlow);
				diamond(vertices, pose, point[0], point[1], point[2], sparkSize,
						basis.right(), basis.up(), core, edge);
			}
		}
	}

	private static float[] orbitPoint(Subject subject, float centerY, float radius, float tilt, float angle) {
		float cos = Mth.cos(angle);
		float sin = Mth.sin(angle);
		return new float[]{
				subject.x() + cos * radius,
				centerY + sin * radius * Mth.sin(tilt),
				subject.z() + sin * radius * Mth.cos(tilt)
		};
	}

	/**
	 * A ribbon between two radii, optionally tilted out of the horizontal plane.
	 * The right/back basis lets halos and crowns follow the wearer's facing.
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

	private static void diamond(VertexConsumer vertices, PoseStack.Pose pose,
			float x, float y, float z, float size, Vector3f right, Vector3f up,
			int coreColor, int edgeColor) {
		float upX = up.x * size;
		float upY = up.y * size;
		float upZ = up.z * size;
		float rightX = right.x * size;
		float rightY = right.y * size;
		float rightZ = right.z * size;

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

		// The additive ray layer does not promise a cull face; emit the reverse
		// winding as well so rings and feathers read from every angle.
		put(vertices, pose, x0, y0, z0, c0);
		put(vertices, pose, x2, y2, z2, c2);
		put(vertices, pose, x1, y1, z1, c1);
	}

	private static void put(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z, int color) {
		vertices.addVertex(pose, x, y, z).setColor(color);
	}

	private static int accent(CosmeticStyle style, int base) {
		return switch (style) {
			case AURA -> mix(base, 0xFF67FFD8, 0.22F);
			case HALO -> mix(base, 0xFFFFFFFF, 0.30F);
			case WINGS -> mix(base, 0xFFC39BFF, 0.32F);
			case CROWN -> mix(base, 0xFFFFD36A, 0.45F);
			case ORBIT -> mix(base, 0xFF9DEBFF, 0.22F);
		};
	}

	private static int mix(int from, int to, float amount) {
		float t = Math.max(0.0F, Math.min(1.0F, amount));
		int red = Math.round(((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
		int green = Math.round(((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
		int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (red << 16) | (green << 8) | blue;
	}

	private static int argb(int color, float alpha) {
		int value = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
		return (value << 24) | (color & 0xFFFFFF);
	}

	private record Subject(float x, float y, float z, float yaw, float height) {
	}

	private record Basis(Vector3f right, Vector3f up) {
	}
}
