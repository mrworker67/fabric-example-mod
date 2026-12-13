package dev.kapy.event;

public abstract class CancellableEvent implements Event {
	private boolean cancelled;

	@Override
	public boolean isCancelled() {
		return cancelled;
	}

	public void cancel() {
		this.cancelled = true;
	}
}
