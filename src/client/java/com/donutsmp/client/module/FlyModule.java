package com.donutsmp.client.module;

import com.donutsmp.client.DonutsmpClient;
import com.donutsmp.client.config.ModConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Fly - actually moves the real player through the world (chunks stream in
 * normally, everything around you renders, you can build, ...).
 *
 * <p>How it works: while enabled the vanilla keyboard input is swapped for a
 * silent one so the normal walking/jumping code never fires, and every client
 * tick we write the desired velocity straight into the player. The client then
 * sends completely ordinary movement packets, which vanilla (and lenient)
 * servers accept as a regular player moving. There is no server-side mod and
 * no magic: real anticheats validate movement server-side, so this is a
 * best-effort bypass - keep per-tick displacement modest, which the 1-10 speed
 * scale does (0.08-0.8 blocks per tick, far below vanilla's "moved too
 * quickly" threshold of 100 blocks per packet).</p>
 */
public class FlyModule extends Module {
	private final ModConfig config;
	private ClientInput originalInput;

	public FlyModule(ModConfig config) {
		super("Fly", Category.WORLD);
		this.config = config;
	}

	@Override
	public int getKeyCode() {
		return this.config.flyKey;
	}

	@Override
	public void setKeyCode(int keyCode) {
		this.config.flyKey = keyCode;
	}

	public double getSpeed() {
		return this.config.flySpeed;
	}

	public void setSpeed(double value) {
		this.config.flySpeed = ModConfig.clampFlySpeed(value);
	}

	@Override
	protected boolean onEnable() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (mc.level == null || player == null || mc.gameMode == null || !player.isAlive()
			|| player.isPassenger() || player.isDeadOrDying() || mc.gameMode.isSpectator()) {
			if (player != null) {
				player.displayClientMessage(Component.literal("Fly can't start right now.").withStyle(ChatFormatting.RED), false);
			}
			return false;
		}
		// Freecam and Fly control the same body - never both at once.
		FreecamModule freecam = DonutsmpClient.getFreecam();
		if (freecam != null && freecam.isEnabled()) {
			freecam.setEnabled(false);
		}
		this.originalInput = player.input;
		player.input = new SilentInput();
		return true;
	}

	@Override
	protected boolean onDisable() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player != null && !player.isRemoved()) {
			if (this.originalInput != null) {
				player.input = this.originalInput;
			}
			this.originalInput = null;
			player.setDeltaMovement(Vec3.ZERO);
		}
		return true;
	}

	/**
	 * Called every client tick while enabled. Writes the flight velocity.
	 *
	 * @return {@code false} when the fly can no longer be used (and the caller
	 *         should disable the module). Opening a screen only pauses the
	 *         movement - the module stays on, like Freecam.
	 */
	public boolean tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (mc.level == null || player == null || !player.isAlive() || player.isDeadOrDying()
			|| player.isPassenger() || (mc.gameMode != null && mc.gameMode.isSpectator())) {
			return false;
		}
		if (mc.screen != null) {
			// Typing in chat / having a screen open must not turn the fly off.
			return true;
		}

		Options options = mc.options;
		int fwd = options.keyUp.isDown() ? 1 : (options.keyDown.isDown() ? -1 : 0);
		int strafe = options.keyRight.isDown() ? 1 : (options.keyLeft.isDown() ? -1 : 0);
		int vert = options.keyJump.isDown() ? 1 : (options.keyShift.isDown() ? -1 : 0);

		double speed = this.config.flySpeed;
		double speedH = speed * 0.08;   // blocks per tick: 0.08 - 0.8 (1.6 - 16 blocks/s)
		double speedV = speed * 0.08;

		// Direction from the player's yaw. forward = view direction, right = cross(forward, up).
		double yaw = Math.toRadians(player.getYRot());
		double fx = -Math.sin(yaw);
		double fz = Math.cos(yaw);
		double rx = -fz;
		double rz = fx;

		double dx = (fx * fwd + rx * strafe) * speedH;
		double dz = (fz * fwd + rz * strafe) * speedH;
		double dy = vert * speedV;

		Vec3 motion = player.getDeltaMovement();
		if (dx == 0.0 && dz == 0.0) {
			// No directional input: bleed off horizontal speed instead of an instant stop.
			dx = motion.x * 0.55;
			dz = motion.z * 0.55;
		}
		if (vert == 0) {
			// Hover: hold altitude (see class doc - we re-set y every tick, so no drift).
			dy = 0.0;
		}
		player.setDeltaMovement(dx, dy, dz);
		// Flying never causes fall damage.
		player.fallDistance = 0.0f;
		return true;
	}

	/**
	 * Keyboard input whose tick() wipes everything vanilla would read, so the
	 * normal walk/jump/sprint code stays quiet while Fly controls the body.
	 */
	private static final class SilentInput extends ClientInput {
		@Override
		public void tick() {
			this.keyPresses = Input.EMPTY;
			this.moveVector = Vec2.ZERO;
		}
	}
}
