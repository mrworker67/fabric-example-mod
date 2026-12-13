package dev.krypton.mixin;

import dev.krypton.event.EventBus;
import dev.krypton.event.MouseButtonEvent;
import dev.krypton.event.MouseScrollEvent;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts MouseButtonEvent / MouseScrollEvent before vanilla handles them. */
@Mixin(MouseHandler.class)
public abstract class MouseMixin {
	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void krypton$onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		MouseButtonEvent event = new MouseButtonEvent(info.button(), action, 0, 0);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void krypton$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		MouseScrollEvent event = new MouseScrollEvent(0, 0, horizontal, vertical);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}
}
