package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyTheme;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * WASD, space and the two mouse buttons as small keycaps that light up while
 * held.
 */
public class KeystrokesModule extends HudModule {
	private static final int KEY = 14;
	private static final int GAP = 2;
	private static final int SPACE_HEIGHT = 12;
	private static final int MOUSE_WIDTH = 22;

	private static final int KEY_EDGE = 0xFF24242B;
	private static final int KEY_FILL = 0xFF101014;
	private static final int KEY_TEXT = 0xFF9A9AA4;
	private static final int KEY_SHEEN = 0x12FFFFFF;

	public KeystrokesModule() {
		super("keystrokes", "Keystrokes", "Shows WASD, space and mouse buttons.", 99.0, 1.0);
		this.background.set(false);
	}

	@Override
	public int contentWidth() {
		return KEY * 3 + GAP * 2;
	}

	@Override
	public int contentHeight() {
		return KEY + GAP + KEY + GAP + SPACE_HEIGHT + GAP + KEY;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		Minecraft minecraft = Minecraft.getInstance();
		var options = minecraft.options;
		int wide = contentWidth();
		int rowOne = y;
		int rowTwo = rowOne + KEY + GAP;
		int rowThree = rowTwo + KEY + GAP;
		int rowFour = rowThree + SPACE_HEIGHT + GAP;

		key(graphics, "W", x + KEY + GAP, rowOne, KEY, KEY, options.keyUp.isDown());
		key(graphics, "A", x, rowTwo, KEY, KEY, options.keyLeft.isDown());
		key(graphics, "S", x + KEY + GAP, rowTwo, KEY, KEY, options.keyDown.isDown());
		key(graphics, "D", x + (KEY + GAP) * 2, rowTwo, KEY, KEY, options.keyRight.isDown());

		key(graphics, "SPACE", x, rowThree, wide, SPACE_HEIGHT, options.keyJump.isDown());

		key(graphics, "LMB", x, rowFour, MOUSE_WIDTH, KEY, minecraft.mouseHandler.isLeftPressed());
		key(graphics, "RMB", x + MOUSE_WIDTH + GAP, rowFour, MOUSE_WIDTH, KEY,
				minecraft.mouseHandler.isRightPressed());
	}

	/**
	 * A keycap: shadow-free rounded edge, dark face with a top sheen, and a
	 * near-white face with dark text while held.
	 */
	private static void key(GuiGraphics graphics, String label, int x, int y, int width, int height, boolean pressed) {
		KapyTheme.roundedRect(graphics, x, y, width, height, 4, pressed ? 0xFFFFFFFF : KEY_EDGE);
		KapyTheme.roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, 3,
				pressed ? KapyTheme.TEXT : KEY_FILL);

		if (!pressed) {
			graphics.fill(x + 3, y + 1, x + width - 3, y + 2, KEY_SHEEN);
		}

		Font font = Minecraft.getInstance().font;
		int color = pressed ? 0xFF0A0A0C : KEY_TEXT;
		graphics.drawString(font, label, x + (width - font.width(label)) / 2, y + (height - 8) / 2, color, false);
	}
}
