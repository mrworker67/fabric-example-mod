package dev.krypton.event;

import net.minecraft.client.player.LocalPlayer;

public class PlayerTickEvent implements Event {
	public final LocalPlayer player;

	public PlayerTickEvent(LocalPlayer player) {
		this.player = player;
	}
}
