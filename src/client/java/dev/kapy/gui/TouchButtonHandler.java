package dev.kapy.gui;

import dev.kapy.KapyClient;
import dev.kapy.event.ClientTickEvent;
import dev.kapy.event.HudRenderEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.impl.ClickGUI;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Always-on "Kc" button for Android/touch launchers (Pojav, Zalith 2, ...)
 * where there is no Right Shift key to open the ClickGUI.
 *
 * <p>Drawn in the top-left corner while no screen is open; tapping it (the
 * launcher emulates a mouse press) opens the Kapy+ ClickGUI module exactly
 * like Right Shift does on PC. Controlled by ClickGUI's "Touch Button"
 * setting. All GLFW polling is guarded: if a launcher's GLFW backend does
 * not support it, polling disables itself instead of crashing.
 */
public class TouchButtonHandler {
	private static final Logger LOGGER = LoggerFactory.getLogger(KapyClient.MOD_ID);

	public static final int X = 6;
	public static final int Y = 6;
	public static final int WIDTH = 30;
	public static final int HEIGHT = 22;

	private static boolean enabled = true;
	private static boolean glfwBroken;

	private boolean wasDown;
	private final double[] cursorX = new double[1];
	private final double[] cursorY = new double[1];

	public static void setEnabled(boolean enabled) {
		TouchButtonHandler.enabled = enabled;
	}

	public static boolean isEnabled() {
		return enabled;
	}

	@Subscribe
	public void onHudRender(HudRenderEvent event) {
		if (!enabled) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.font == null || mc.screen != null || mc.player == null) {
			return;
		}
		ClickGUI clickGui = KapyClient.getInstance() == null
				? null
				: KapyClient.getInstance().getModuleManager().getModule(ClickGUI.class);
		int accent = clickGui != null ? clickGui.getAccentArgb() : 0xFF7A5CFF;
		GuiGraphics graphics = event.graphics;
		graphics.fill(X, Y, X + WIDTH, Y + HEIGHT, 0xE6111118);
		graphics.fill(X, Y, X + WIDTH, Y + 1, accent);
		String label = "Kc";
		int textX = X + (WIDTH - mc.font.width(label)) / 2;
		graphics.drawString(mc.font, Component.literal(label), textX, Y + 7, accent, false);
	}

	@Subscribe
	public void onClientTick(ClientTickEvent event) {
		if (!enabled || glfwBroken) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null || mc.screen != null) {
			wasDown = false;
			return;
		}
		try {
			long handle = mc.getWindow().handle();
			GLFW.glfwGetCursorPos(handle, cursorX, cursorY);
			boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			int framebufferW = mc.getWindow().getWidth();
			int framebufferH = mc.getWindow().getHeight();
			if (down && !wasDown && framebufferW > 0 && framebufferH > 0) {
				double scaleX = (double) mc.getWindow().getGuiScaledWidth() / framebufferW;
				double scaleY = (double) mc.getWindow().getGuiScaledHeight() / framebufferH;
				int guiX = (int) (cursorX[0] * scaleX);
				int guiY = (int) (cursorY[0] * scaleY);
				if (guiX >= X && guiX < X + WIDTH && guiY >= Y && guiY < Y + HEIGHT) {
					openClickGui();
				}
			}
			wasDown = down;
		} catch (Throwable t) {
			// Some mobile GLFW backends throw on unsupported queries; never crash from polling.
			glfwBroken = true;
			LOGGER.warn("Touch button polling disabled (GLFW unsupported on this launcher): {}", t.toString());
		}
	}

	private void openClickGui() {
		KapyClient kapy = KapyClient.getInstance();
		if (kapy == null) {
			return;
		}
		ClickGUI clickGui = kapy.getModuleManager().getModule(ClickGUI.class);
		if (clickGui != null && !clickGui.isEnabled()) {
			clickGui.setEnabled(true);
		}
	}
}
