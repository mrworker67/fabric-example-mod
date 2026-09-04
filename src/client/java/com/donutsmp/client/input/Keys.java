package com.donutsmp.client.input;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Small helpers for turning raw GLFW key codes into readable key names.
 */
public final class Keys {
	private Keys() {
	}

	/** Human readable name for a GLFW key code, e.g. {@code F6} or {@code Unbound}. */
	public static String displayName(int keyCode) {
		if (keyCode <= 0) {
			return "Unbound";
		}
		return InputConstants.Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
	}
}
