package dev.krypton.event;

import net.minecraft.client.multiplayer.ClientLevel;

public class WorldTickEvent implements Event {
	public final ClientLevel level;

	public WorldTickEvent(ClientLevel level) {
		this.level = level;
	}
}
