package com.example.client.mixin;

import com.example.client.FastTotemClient;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void fasttotem$equipTotemBeforeUse(CallbackInfo ci) {
		if (FastTotemClient.tryEquip((Minecraft) (Object) this)) {
			ci.cancel();
		}
	}
}
