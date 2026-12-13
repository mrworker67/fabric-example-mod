package dev.kapy.module.impl;

import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

/** Sprint - Module that automatically sprints for you (MISC). */
public class Sprint extends Module {
	public Sprint() {
		super("Sprint", "Module that automatically sprints for you", ModuleCategory.MISC, 0L);
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		LocalPlayer player = event.player;
		if (player == null || player.input == null || player.input.keyPresses == null) {
			return;
		}
		Input input = player.input.keyPresses;
		// Keep sprinting while moving forwards (original: onWorldTick).
		player.setSprinting(input.forward() && !player.isCrouching());
	}
}
