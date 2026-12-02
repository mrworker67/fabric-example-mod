package com.kapi.client.mixin;

import com.kapi.client.module.modules.ZoomModule;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void kapi$applyZoom(Camera camera, float partialTicks, boolean applyEffects, CallbackInfoReturnable<Float> info) {
		if (applyEffects) {
			float multiplier = ZoomModule.fovMultiplier();
			if (multiplier != 1.0F) {
				info.setReturnValue(info.getReturnValue() * multiplier);
			}
		}
	}
}
