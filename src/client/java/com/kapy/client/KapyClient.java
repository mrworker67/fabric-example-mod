package com.kapy.client;

import com.kapy.Kapy;
import com.kapy.client.antivanish.GuardianAlert;
import com.kapy.client.gui.KapyScreen;
import com.kapy.client.hud.HudRenderer;
import com.kapy.client.module.ModuleManager;
import com.kapy.client.module.Modules;
import com.kapy.client.render.AuroraSkyRenderer;
import com.kapy.client.render.CosmeticsRenderer;
import com.kapy.client.render.EspRenderer;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import org.lwjgl.glfw.GLFW;

public class KapyClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Kapy.id("client"));

	private static KeyMapping openGuiKey;
	private static KeyMapping zoomKey;
	private static KeyMapping freelookKey;

	@Override
	public void onInitializeClient() {
		ModuleManager.load();

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.kapy.open_gui",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				CATEGORY
		));

		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.kapy.zoom",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_C,
				CATEGORY
		));

		freelookKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.kapy.freelook",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_LEFT_ALT,
				CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openGuiKey.consumeClick()) {
				toggle(client);
			}
			Modules.tick();
		});

		WorldRenderEvents.BEFORE_ENTITIES.register(AuroraSkyRenderer::render);
		WorldRenderEvents.BEFORE_ENTITIES.register(CosmeticsRenderer::render);

		// Boxes, glows and tracers are submitted by the world-pass mixin. Only
		// labels and health bars use the HUD pipeline.
		HudElementRegistry.addFirst(Kapy.id("esp"), (graphics, deltaTracker) -> EspRenderer.renderOverlay(graphics));
		HudElementRegistry.addLast(Kapy.id("hud"), (graphics, deltaTracker) -> HudRenderer.render(graphics));
		// Registered after the HUD so the guardian alert is drawn over the cards,
		// not stacked underneath them.
		HudElementRegistry.addLast(Kapy.id("guardian_alert"), (graphics, deltaTracker) -> GuardianAlert.render(graphics));

		Kapy.LOGGER.info("{} ready - press Right Shift to open the interface", Kapy.NAME);
	}

	private static void toggle(Minecraft client) {
		if (client.screen instanceof KapyScreen screen) {
			// Run the real close path so pending edits are saved and the exit
			// animation is not bypassed.
			screen.onClose();
		} else if (client.screen == null) {
			client.setScreen(new KapyScreen());
		}
	}

	public static KeyMapping getOpenGuiKey() {
		return openGuiKey;
	}

	public static KeyMapping getZoomKey() {
		return zoomKey;
	}

	public static KeyMapping getFreelookKey() {
		return freelookKey;
	}
}
