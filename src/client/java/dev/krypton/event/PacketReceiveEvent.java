package dev.krypton.event;

import net.minecraft.network.protocol.Packet;

public class PacketReceiveEvent extends CancellableEvent {
	public Packet<?> packet;

	public PacketReceiveEvent(Packet<?> packet) {
		this.packet = packet;
	}
}
