package com.kapi.client;

import com.kapi.Kapi;
import com.kapi.client.gui.KapiScreen;
import com.kapi.client.module.ModuleManager;
import com.kapi.client.module.modules.ZoomModule;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import org.lwjgl.glfw.GLFW;

public class KapiClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Kapi.id("client"));

	private static KeyMapping openGuiKey;
	private static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		ModuleManager.load();

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.kapi.open_gui",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				CATEGORY
		));

		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.kapi.zoom",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_C,
				CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openGuiKey.consumeClick()) {
				toggle(client);
			}
			ZoomModule.tick();
		});

		Kapi.LOGGER.info("{} ready - press Right Shift to open the interface", Kapi.NAME);
	}

	private static void toggle(Minecraft client) {
		if (client.screen instanceof KapiScreen) {
			client.setScreen(null);
		} else if (client.screen == null) {
			client.setScreen(new KapiScreen());
		}
	}

	public static KeyMapping getOpenGuiKey() {
		return openGuiKey;
	}

	public static KeyMapping getZoomKey() {
		return zoomKey;
	}
}
