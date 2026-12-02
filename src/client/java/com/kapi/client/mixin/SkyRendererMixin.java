package com.kapi.client.mixin;

import com.kapi.client.module.Modules;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void kapi$skyColour(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo info) {
		if (Modules.CUSTOM_SKY.auroraActive() && state.skybox == DimensionType.Skybox.OVERWORLD) {
			state.skyColor = Modules.CUSTOM_SKY.skyColor();
			if (state.sunriseAndSunsetColor != 0) {
				state.sunriseAndSunsetColor = Modules.CUSTOM_SKY.horizonColor();
			}
			state.starBrightness = Math.max(state.starBrightness, 0.85F);
		}
	}
}
