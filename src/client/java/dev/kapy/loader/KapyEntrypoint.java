package dev.kapy.loader;

import dev.kapy.KapyClient;
import dev.kapy.event.ClientTickEvent;
import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.WorldTickEvent;
import dev.kapy.module.impl.ClickGUI;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric client entrypoint (original jar: preLaunch + client entrypoints of
 * the same name). Wires Fabric's tick hook into Kapy's EventBus and polls
 * Right Shift, which opens the ClickGUI module - exactly like the original.
 */
public class KapyEntrypoint implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger(KapyClient.MOD_ID);

	private boolean rightShiftWasDown;

	@Override
	public void onInitializeClient() {
		new KapyClient().initialize();
		LOGGER.info("Kapy client ready - press Right Shift to open the ClickGUI");

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			KapyClient kapy = KapyClient.getInstance();
			if (kapy == null) {
				return;
			}
			kapy.getEventBus().dispatch(new ClientTickEvent());
			if (client.player != null) {
				kapy.getEventBus().dispatch(new PlayerTickEvent(client.player));
			}
			if (client.level != null) {
				kapy.getEventBus().dispatch(new WorldTickEvent(client.level));
			}
			kapy.flushConfigIfQueued();
			pollClickGuiKey(client, kapy);
		});
	}

	private void pollClickGuiKey(Minecraft client, KapyClient kapy) {
		if (client.getWindow() == null) {
			return;
		}
		boolean down = GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		if (down && !rightShiftWasDown) {
			ClickGUI clickGui = kapy.getModuleManager().getModule(ClickGUI.class);
			if (clickGui != null) {
				clickGui.toggle();
			}
		}
		rightShiftWasDown = down;
	}
}
