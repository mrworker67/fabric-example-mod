package com.donutsmp.client.mixin;

import com.donutsmp.client.input.InputEngine;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"))
	private void donutsmp$onKeyPress(long window, int action, KeyEvent keyEvent, CallbackInfo ci) {
		InputEngine.handleKey(action, keyEvent.key());
	}
}
