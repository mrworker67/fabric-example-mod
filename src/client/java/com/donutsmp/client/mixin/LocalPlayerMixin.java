package com.donutsmp.client.mixin;

import com.donutsmp.client.freecam.FreecamController;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
	/**
	 * While Freecam is active the real player must not move at all: cancel the
	 * whole AI step (movement, physics, jumping, input reads). The body stays
	 * exactly where it was when Freecam was turned on.
	 */
	@Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
	private void donutsmp$freezeWhileFreecam(CallbackInfo ci) {
		if (FreecamController.INSTANCE.isActive()) {
			ci.cancel();
		}
	}
}
