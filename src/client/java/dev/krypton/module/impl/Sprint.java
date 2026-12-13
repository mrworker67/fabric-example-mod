package dev.krypton.module.impl;

import dev.krypton.event.PlayerTickEvent;
import dev.krypton.event.Subscribe;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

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
		Input input = player.input.keyPresses;
		// Keep sprinting while moving forwards (original: onWorldTick).
		player.setSprinting(input.forward() && !player.isCrouching());
	}
}
