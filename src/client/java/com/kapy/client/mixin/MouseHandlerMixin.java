package com.kapy.client.mixin;

import com.kapy.client.module.Modules;
import com.kapy.client.module.modules.CpsModule;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onButton", at = @At("HEAD"))
	private void kapy$countClick(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo info) {
		if (action != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) {
			return;
		}
		if (!Modules.CPS.isEnabled()) {
			return;
		}
		CpsModule.recordClick(buttonInfo.button());
	}
}
