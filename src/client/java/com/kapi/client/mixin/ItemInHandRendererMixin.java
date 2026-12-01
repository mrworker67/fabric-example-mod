package com.kapi.client.mixin;

import com.kapi.client.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
	@Inject(method = "renderHandsWithItems", at = @At("HEAD"))
	private void kapi$viewmodelStart(float frameInterp, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int lightCoords, CallbackInfo info) {
		if (Modules.VIEWMODEL.isEnabled()) {
			poseStack.pushPose();
			Modules.VIEWMODEL.apply(poseStack);
		}
	}

	@Inject(method = "renderHandsWithItems", at = @At("RETURN"))
	private void kapi$viewmodelEnd(float frameInterp, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int lightCoords, CallbackInfo info) {
		if (Modules.VIEWMODEL.isEnabled()) {
			poseStack.popPose();
		}
	}
}
