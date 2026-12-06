package com.kapy.client.mixin;

import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.ZoomModule;
import com.kapy.client.render.WorldProjection;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void kapy$applyZoom(Camera camera, float partialTicks, boolean applyEffects, CallbackInfoReturnable<Float> info) {
		if (applyEffects) {
			float multiplier = ZoomModule.fovMultiplier();
			if (multiplier != 1.0F) {
				info.setReturnValue(info.getReturnValue() * multiplier);
			}
		}
	}

	/**
	 * Marks the start of a level render so the next projection matrix captured is
	 * the world one, not the unzoomed matrix used for chunk culling.
	 */
	@Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
	private void kapy$beginWorldFrame(DeltaTracker deltaTracker, CallbackInfo info) {
		WorldProjection.beginFrame();
	}

	/**
	 * Keeps a copy of the world projection matrix, so the screen-space ESP can
	 * align its boxes through zoom and FOV effects without guessing the field of
	 * view. Only the first call per frame is taken; see {@link WorldProjection}.
	 */
	@Inject(method = "getProjectionMatrix(F)Lorg/joml/Matrix4f;", at = @At("RETURN"))
	private void kapy$captureProjection(float fovDegrees, CallbackInfoReturnable<Matrix4f> info) {
		WorldProjection.capture(info.getReturnValue());
	}

	/**
	 * The freelook camera sits behind the player, so a first-person hand at that
	 * position would float in mid-air. Skipping the call itself keeps the hand
	 * renderer's pose stack balanced.
	 */
	@Redirect(method = "renderItemInHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"))
	private void kapy$hideFreelookHand(ItemInHandRenderer renderer, float partialTick, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int lightCoords) {
		if (!Modules.FREELOOK.isActive() && Modules.FREELOOK.weight() <= 0.01F) {
			renderer.renderHandsWithItems(partialTick, poseStack, collector, player, lightCoords);
		}
	}
}
