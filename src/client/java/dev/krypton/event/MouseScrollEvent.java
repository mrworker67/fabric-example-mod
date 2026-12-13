package dev.krypton.event;

public class MouseScrollEvent extends CancellableEvent {
	public final double x;
	public final double y;
	public final double horizontal;
	public final double vertical;

	public MouseScrollEvent(double x, double y, double horizontal, double vertical) {
		this.x = x;
		this.y = y;
		this.horizontal = horizontal;
		this.vertical = vertical;
	}
}
