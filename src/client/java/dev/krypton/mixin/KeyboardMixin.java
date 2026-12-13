package dev.krypton.mixin;

import dev.krypton.event.EventBus;
import dev.krypton.event.KeyInputEvent;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts KeyInputEvent before vanilla handles a key. Cancelling suppresses it. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void krypton$onKeyPress(long window, int action, KeyEvent input, CallbackInfo ci) {
		KeyInputEvent event = new KeyInputEvent(input, action, window);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}
}
