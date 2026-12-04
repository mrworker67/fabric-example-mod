package com.kapy.client.mixin;

import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.FreelookModule;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	/**
	 * Vanilla only submits the local player while the camera is detached, and the
	 * first-person hand is drawn from the camera type, not this flag. Pretending
	 * to be detached once the freelook camera is actually behind the player makes
	 * the body render without switching the game out of first person.
	 */
	@Inject(method = "isDetached", at = @At("HEAD"), cancellable = true)
	private void kapy$freelookDetached(CallbackInfoReturnable<Boolean> info) {
		if (Modules.FREELOOK.cameraDistance() > 0.45F) {
			info.setReturnValue(true);
		}
	}

	@Inject(method = "setup", at = @At("TAIL"))
	private void kapy$freelook(Level level, Entity entity, boolean thirdPerson, boolean detached, float partialTick, CallbackInfo info) {
		Minecraft minecraft = Minecraft.getInstance();
		if (entity != minecraft.player) {
			return;
		}

		FreelookModule freelook = Modules.FREELOOK;
		freelook.prepareFrame();

		float weight = freelook.weight();
		if (weight <= 0.001F) {
			return;
		}

		Camera camera = (Camera) (Object) this;
		float baseYaw = camera.yRot();
		float basePitch = camera.xRot();
		float yaw = baseYaw + wrap(freelook.yaw() - baseYaw) * weight;
		float pitch = basePitch + (freelook.pitch() - basePitch) * weight;

		this.setRotation(yaw, pitch);

		float distance = freelook.cameraDistance();
		if (distance > 0.001F) {
			double yawRadians = Math.toRadians(yaw);
			double pitchRadians = Math.toRadians(pitch);
			double lookX = -Math.sin(yawRadians) * Math.cos(pitchRadians);
			double lookY = -Math.sin(pitchRadians);
			double lookZ = Math.cos(yawRadians) * Math.cos(pitchRadians);
			Vec3 position = camera.position();
			// No collision check here: the detached camera may pass through blocks.
			this.setPosition(position.x - lookX * distance, position.y - lookY * distance, position.z - lookZ * distance);
		}
	}

	private static float wrap(float degrees) {
		float wrapped = degrees % 360.0F;
		if (wrapped >= 180.0F) {
			wrapped -= 360.0F;
		}
		if (wrapped < -180.0F) {
			wrapped += 360.0F;
		}
		return wrapped;
	}
}
