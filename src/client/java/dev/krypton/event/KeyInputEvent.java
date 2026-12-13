package dev.krypton.event;

import net.minecraft.client.input.KeyEvent;

/**
 * @param input  GLFW key/scancode/modifiers (KeyEvent.key() is the GLFW key code)
 * @param action GLFW action: 1 = press, 0 = release, 2 = repeat
 */
public class KeyInputEvent extends CancellableEvent {
	public final KeyEvent input;
	public final int action;
	public final long windowHandle;

	public KeyInputEvent(KeyEvent input, int action, long windowHandle) {
		this.input = input;
		this.action = action;
		this.windowHandle = windowHandle;
	}
}
