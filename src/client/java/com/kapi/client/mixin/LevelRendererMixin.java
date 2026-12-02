package com.kapi.client.mixin;

import com.kapi.client.module.Modules;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.ARGB;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	@Redirect(method = "renderBlockOutline", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;black(I)I"))
	private static int kapi$outlineColor(int alpha) {
		return Modules.BLOCK_OUTLINE.isEnabled() ? Modules.BLOCK_OUTLINE.renderColor() : ARGB.black(alpha);
	}

	@Redirect(method = "renderBlockOutline", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getAppropriateLineWidth()F"))
	private float kapi$outlineWidth(Window window) {
		if (Modules.BLOCK_OUTLINE.isEnabled()) {
			return Math.max(0.1F, Modules.BLOCK_OUTLINE.visibleWidth());
		}
		return window.getAppropriateLineWidth();
	}
}
