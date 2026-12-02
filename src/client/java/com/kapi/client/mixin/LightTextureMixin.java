package com.kapi.client.mixin;

import com.kapi.client.module.Modules;
import com.mojang.blaze3d.buffers.Std140Builder;

import net.minecraft.client.renderer.LightTexture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public class LightTextureMixin {
	// The seventh float in the lightmap UBO is the gamma/brightness value.
	@Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 6))
	private Std140Builder kapi$fullbright(Std140Builder builder, float brightness) {
		float target = Modules.FULLBRIGHT.visibleBrightness();
		return builder.putFloat(Math.min(1.0F, Math.max(brightness, target)));
	}
}
