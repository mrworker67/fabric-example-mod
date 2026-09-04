package com.donutsmp.client.mixin;

import com.donutsmp.client.freecam.FreecamController;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setPosition(Vec3 vec3);

	/**
	 * Right after vanilla positions the camera at the (frozen) player's eye we
	 * displace it by the freecam offset. Because {@code Camera#setup} runs on
	 * every rendered frame this also lets us integrate movement smoothly using
	 * the frame's partial tick.
	 */
	@Inject(method = "setup", at = @At("TAIL"))
	private void donutsmp$freecam(Level level, Entity entity, boolean detached, boolean mirrored,
		float partialTick, CallbackInfo ci) {
		Vec3 pos = FreecamController.INSTANCE.onCameraFrame((Camera) (Object) this, partialTick);
		if (pos != null) {
			this.setPosition(pos);
		}
	}
}
