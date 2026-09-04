package com.donutsmp.client.freecam;

import com.donutsmp.client.module.FreecamModule;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3fc;

/**
 * Runtime state of the freecam: whether it is active, the world-space offset
 * the camera is displaced by, and per-frame movement logic.
 *
 * <p>The camera mixin calls {@link #onCameraFrame} once per rendered frame,
 * right after vanilla has positioned the camera at the (frozen) player's eye.
 * We move the offset using the frame's partial tick and then re-place the
 * camera at {@code eye + offset}. Because the local player is frozen (see the
 * {@code LocalPlayer} mixin) the base eye position never changes, so the
 * offset is never double applied.</p>
 */
public final class FreecamController {
	public static final FreecamController INSTANCE = new FreecamController();

	/**
	 * Blocks travelled per tick per speed-unit. A speed setting of 1 therefore
	 * moves at ~3 blocks/second and 5 at ~15 blocks/second.
	 */
	private static final double BLOCKS_PER_TICK_PER_SPEED = 0.15;

	private boolean active;
	private Vec3 offset = Vec3.ZERO;
	private boolean wasInvisible;
	private FreecamModule module;

	private FreecamController() {
	}

	public boolean isActive() {
		return this.active;
	}

	public FreecamModule getModule() {
		return this.module;
	}

	public boolean enable(FreecamModule module, Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			return false;
		}
		this.active = true;
		this.module = module;
		this.offset = Vec3.ZERO;
		this.wasInvisible = player.isInvisible();
		player.setInvisible(true);
		player.stopUsingItem();
		return true;
	}

	public void disable(Minecraft mc) {
		if (!this.active) {
			return;
		}
		this.active = false;
		this.module = null;
		this.offset = Vec3.ZERO;
		LocalPlayer player = mc.player;
		if (player != null && !player.isRemoved()) {
			player.setInvisible(this.wasInvisible);
			// Drop any velocity that accumulated while the body was frozen, so it
			// does not drift after the freecam is turned off.
			player.setDeltaMovement(Vec3.ZERO);
		}
	}

	/** Called every client tick to auto-disable when the world state no longer allows freecam. */
	public void onClientEndTick(Minecraft mc) {
		if (!this.active) {
			return;
		}
		LocalPlayer player = mc.player;
		if (mc.level == null || player == null || !player.isAlive() || player.isDeadOrDying()
			|| player.isPassenger() || (mc.gameMode != null && mc.gameMode.isSpectator())) {
			if (this.module != null) {
				this.module.setEnabled(false);
			}
		}
	}

	/**
	 * Called from the {@code Camera} mixin once per rendered frame after
	 * {@code Camera#setup}. Moves the freecam if movement keys are held and
	 * returns the world position the camera should be placed at, or
	 * {@code null} when the freecam is not active.
	 */
	public Vec3 onCameraFrame(Camera camera, float partialTick) {
		if (!this.active) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			move(camera, mc, partialTick);
		}
		// Always keep the offset applied (even while a screen is open) so the
		// camera does not snap back to the frozen body behind a GUI.
		return camera.position().add(this.offset);
	}

	private void move(Camera camera, Minecraft mc, float partialTick) {
		// Don't fly around while a screen (GUI, chat, inventory...) is open, or
		// while a debug panorama screenshot rotates the camera itself.
		if (mc.screen != null || mc.gameRenderer.getPanoramicScreenshotParameters() != null) {
			return;
		}
		Options options = mc.options;

		boolean forward = options.keyUp.isDown();
		boolean backward = options.keyDown.isDown();
		boolean left = options.keyLeft.isDown();
		boolean right = options.keyRight.isDown();
		boolean up = options.keyJump.isDown();
		boolean down = options.keyShift.isDown();

		int fwd = forward ? 1 : (backward ? -1 : 0);
		int strafe = left ? 1 : (right ? -1 : 0);
		int vert = up ? 1 : (down ? -1 : 0);
		if (fwd == 0 && strafe == 0 && vert == 0) {
			return;
		}

		FreecamModule freecam = this.module;
		double hSpeed = freecam != null ? freecam.getHorizontalSpeed() : 2.0;
		double vSpeed = freecam != null ? freecam.getVerticalSpeed() : 2.0;
		double step = partialTick * BLOCKS_PER_TICK_PER_SPEED;

		// Axes are taken straight from the (already rotated) camera so the signs
		// always match what the player sees: forward = view direction (creative
		// style, so it includes pitch), strafe = horizontal camera left vector.
		Vector3fc view = camera.forwardVector();
		Vector3fc leftVec = camera.leftVector();

		double h = hSpeed * step;
		double dx = (view.x() * fwd + leftVec.x() * strafe) * h;
		double dy = view.y() * fwd * h + vert * vSpeed * step;
		double dz = (view.z() * fwd + leftVec.z() * strafe) * h;

		if (dx != 0.0 || dy != 0.0 || dz != 0.0) {
			this.offset = this.offset.add(dx, dy, dz);
		}
	}
}
