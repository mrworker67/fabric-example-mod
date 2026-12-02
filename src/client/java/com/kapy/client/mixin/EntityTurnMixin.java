package com.kapy.client.mixin;

import com.kapy.client.module.Modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityTurnMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void kapy$freelookTurn(double yaw, double pitch, CallbackInfo info) {
		if ((Object) this == Minecraft.getInstance().player && Modules.FREELOOK.isActive()) {
			Modules.FREELOOK.addLook(yaw, pitch);
			info.cancel();
		}
	}
}
