package dev.kapy.event;

import net.minecraft.client.gui.screens.Screen;

public class ScreenOpenEvent extends CancellableEvent {
	public Screen screen;

	public ScreenOpenEvent(Screen screen) {
		this.screen = screen;
	}
}
