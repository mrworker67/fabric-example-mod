package com.donutsmp.client;

import com.donutsmp.Donutsmp;
import com.donutsmp.client.config.ModConfig;
import com.donutsmp.client.freecam.FreecamController;
import com.donutsmp.client.gui.GuiTheme;
import com.donutsmp.client.input.InputEngine;
import com.donutsmp.client.input.Keys;	import com.donutsmp.client.module.FlyModule;
import com.donutsmp.client.module.FreecamModule;
import com.donutsmp.client.module.Module;
import com.donutsmp.client.module.ModuleManager;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * Client entry point. Donutsmp is a purely client-side mod: everything is
 * registered here - config, modules, key handling, HUD overlay and the mixin
 * driven Freecam behaviour.
 */
public class DonutsmpClient implements ClientModInitializer {
	public static final ModuleManager MODULES = new ModuleManager();

	private static ModConfig config;
	private static FreecamModule freecam;
	private static FlyModule fly;

	@Override
	public void onInitializeClient() {
		config = ModConfig.load();
		GuiTheme.apply(config.themePink);

		freecam = new FreecamModule(config);
		fly = new FlyModule(config);
		MODULES.register(freecam);
		MODULES.register(fly);

		// Suppress attack/use + force first person while Freecam is active.
		ClientTickEvents.START_CLIENT_TICK.register(InputEngine::onStartTick);
		// Per-tick upkeep of both modules (auto-disable when state no longer allows them).
		ClientTickEvents.END_CLIENT_TICK.register(DonutsmpClient::onEndTick);
		// Leaving the server / level always turns modules off cleanly.
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> disableAll());
		// Persist keybinds and speeds when the game shuts down.
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());

		// In-game indicator while a module is running (rendered above the vanilla HUD).
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Donutsmp.MOD_ID, "module_indicator"),
			DonutsmpClient::renderOverlay);

		Donutsmp.LOGGER.info("Donutsmp Client ready - Freecam: {}, Fly: {}, Click GUI: {}",
			Keys.displayName(freecam.getKeyCode()), Keys.displayName(fly.getKeyCode()),
			Keys.displayName(config.clickGuiKey));
	}

	public static ModConfig getConfig() {
		return config;
	}

	public static FreecamModule getFreecam() {
		return freecam;
	}

	public static FlyModule getFly() {
		return fly;
	}

	private static void disableAll() {
		for (Module module : MODULES.getModules()) {
			if (module.isEnabled()) {
				module.setEnabled(false);
			}
		}
	}

	private static void onEndTick(Minecraft mc) {
		FreecamController.INSTANCE.onClientEndTick(mc);
		if (fly != null && fly.isEnabled() && !fly.tick(mc)) {
			fly.setEnabled(false);
		}
	}

	private static void renderOverlay(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null) {
			return;
		}
		int x = 4;
		int y = mc.getWindow().getGuiScaledHeight() - 20;
		for (Module module : MODULES.getModules()) {
			if (!module.isEnabled()) {
				continue;
			}
			String text = module.getName() + " [" + Keys.displayName(module.getKeyCode()) + "]";
			graphics.fill(x - 2, y - 2, x + mc.font.width(text) + 4, y + 10, 0xB0101018);
			graphics.drawString(mc.font, text, x, y, GuiTheme.ACCENT_1, false);
			y -= 11;
		}
	}
}
