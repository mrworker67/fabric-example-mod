package dev.krypton.event;

/** Reserved for world-space rendering. HUD-space drawing should use {@link HudRenderEvent}. */
public class Render3DEvent implements Event {
	public final float tickDelta;

	public Render3DEvent(float tickDelta) {
		this.tickDelta = tickDelta;
	}
}
