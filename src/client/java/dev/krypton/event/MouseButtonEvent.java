package dev.krypton.event;

public class MouseButtonEvent extends CancellableEvent {
	public final int button;
	public final int action;
	public final double x;
	public final double y;

	public MouseButtonEvent(int button, int action, double x, double y) {
		this.button = button;
		this.action = action;
		this.x = x;
		this.y = y;
	}
}
