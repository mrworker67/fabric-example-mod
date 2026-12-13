package dev.krypton.loader;

import dev.krypton.KryptonClient;
import dev.krypton.event.ClientTickEvent;
import dev.krypton.event.PlayerTickEvent;
import dev.krypton.event.WorldTickEvent;
import dev.krypton.module.impl.ClickGUI;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric client entrypoint (original jar: preLaunch + client entrypoints of
 * the same name). Wires Fabric's tick hook into Krypton's EventBus and polls
 * Right Shift, which opens the ClickGUI module - exactly like the original.
 */
public class KryptonEntrypoint implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger(KryptonClient.MOD_ID);

	private boolean rightShiftWasDown;

	@Override
	public void onInitializeClient() {
		new KryptonClient().initialize();
		LOGGER.info("Krypton client ready - press Right Shift to open the ClickGUI");

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			KryptonClient krypton = KryptonClient.getInstance();
			if (krypton == null) {
				return;
			}
			krypton.getEventBus().dispatch(new ClientTickEvent());
			if (client.player != null) {
				krypton.getEventBus().dispatch(new PlayerTickEvent(client.player));
			}
			if (client.level != null) {
				krypton.getEventBus().dispatch(new WorldTickEvent(client.level));
			}
			krypton.flushConfigIfQueued();
			pollClickGuiKey(client, krypton);
		});
	}

	private void pollClickGuiKey(Minecraft client, KryptonClient krypton) {
		if (client.getWindow() == null) {
			return;
		}
		boolean down = GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		if (down && !rightShiftWasDown) {
			ClickGUI clickGui = krypton.getModuleManager().getModule(ClickGUI.class);
			if (clickGui != null) {
				clickGui.toggle();
			}
		}
		rightShiftWasDown = down;
	}
}
