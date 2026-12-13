package dev.krypton.event;

import net.minecraft.network.protocol.Packet;

public class PacketSendEvent extends CancellableEvent {
	public Packet<?> packet;

	public PacketSendEvent(Packet<?> packet) {
		this.packet = packet;
	}
}
