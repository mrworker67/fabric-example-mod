package dev.kapy.event;

import net.minecraft.client.gui.GuiGraphics;

public class HudRenderEvent implements Event {
	public final GuiGraphics graphics;
	public final float tickDelta;

	public HudRenderEvent(GuiGraphics graphics, float tickDelta) {
		this.graphics = graphics;
		this.tickDelta = tickDelta;
	}
}
