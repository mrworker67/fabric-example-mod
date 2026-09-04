package com.donutsmp.client.input;

import com.donutsmp.client.DonutsmpClient;
import com.donutsmp.client.config.ModConfig;
import com.donutsmp.client.freecam.FreecamController;
import com.donutsmp.client.gui.DonutsmpGui;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Key handling for the Donutsmp GUI key.
 *
 * <p>{@link #handleKey} is invoked from the {@code KeyboardHandler} mixin for
 * every raw key event while the game is running. Only press events (GLFW
 * action 1) are considered, and the key never fires while a screen is open -
 * screens (chat, inventory, our own GUI...) own the keyboard then.</p>
 *
 * <p>Modules are <b>not</b> toggled by their keybinds: the binds shown next to
 * a module in the click GUI are display-only. Modules are activated and
 * deactivated from inside the GUI itself, which is opened with the click GUI
 * key (default: Right Shift).</p>
 */
public final class InputEngine {
	private InputEngine() {
	}

	/** GLFW press action. */
	private static final int ACTION_PRESS = 1;

	/**
	 * Called on the game thread for every raw key press.
	 *
	 * @param action  GLFW action (1 = press, 2 = repeat, 0 = release)
	 * @param keyCode GLFW key code, see {@link net.minecraft.client.input.KeyEvent#key()}
	 */
	public static void handleKey(int action, int keyCode) {
		if (action != ACTION_PRESS) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || mc.level == null || mc.player == null) {
			return;
		}
		ModConfig config = DonutsmpClient.getConfig();
		if (config == null) {
			return;
		}
		if (keyCode == config.clickGuiKey) {
			mc.setScreen(new DonutsmpGui());
		}
	}

	/**
	 * Runs at the start of every client tick while Freecam is active:
	 * forces first-person view and suppresses attack/use clicks so the frozen
	 * body cannot interact with the world from afar.
	 */
	public static void onStartTick(Minecraft mc) {
		if (!FreecamController.INSTANCE.isActive()) {
			return;
		}
		if (!mc.options.getCameraType().isFirstPerson()) {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		}
		mc.options.keyAttack.setDown(false);
		mc.options.keyUse.setDown(false);
	}
}
