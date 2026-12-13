package dev.krypton.mixin;

import dev.krypton.event.EventBus;
import dev.krypton.event.ScreenOpenEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts ScreenOpenEvent (cancellable) whenever a screen is set. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void krypton$onSetScreen(Screen screen, CallbackInfo ci) {
		ScreenOpenEvent event = new ScreenOpenEvent(screen);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}
}
