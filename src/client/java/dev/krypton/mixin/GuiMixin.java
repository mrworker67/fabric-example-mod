package dev.krypton.mixin;

import dev.krypton.event.EventBus;
import dev.krypton.event.HudRenderEvent;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts HudRenderEvent at the end of Gui.render, so HUD modules draw on top. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "render", at = @At("TAIL"))
	private void krypton$onRender(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		EventBus.post(new HudRenderEvent(graphics, deltaTracker.getGameTimeDeltaPartialTick(true)));
	}
}
