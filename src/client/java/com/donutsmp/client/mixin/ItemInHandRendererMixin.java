package com.donutsmp.client.mixin;

import com.donutsmp.client.freecam.FreecamController;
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
	/**
	 * The first person arms/held item are drawn relative to the camera. While
	 * Freecam is active the camera is far away from the frozen body, so the
	 * hands would float around in mid air - hide them entirely.
	 */
	@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void donutsmp$hideHandsWhileFreecam(float partialTick, PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector, LocalPlayer player, int packedLight, CallbackInfo ci) {
		if (FreecamController.INSTANCE.isActive()) {
			ci.cancel();
		}
	}
}
