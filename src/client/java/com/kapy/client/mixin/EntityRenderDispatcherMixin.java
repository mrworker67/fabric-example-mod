package com.kapy.client.mixin;

import com.kapy.client.module.Modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void kapy$hideFreelookBody(Entity entity, Frustum frustum, double x, double y, double z,
			CallbackInfoReturnable<Boolean> info) {
		Minecraft minecraft = Minecraft.getInstance();
		if (entity == minecraft.player
				&& (Modules.FREELOOK.isActive() || Modules.FREELOOK.weight() > 0.01F)) {
			info.setReturnValue(false);
		}
	}
}
