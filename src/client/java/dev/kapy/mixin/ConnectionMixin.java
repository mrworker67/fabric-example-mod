package dev.kapy.mixin;

import dev.kapy.event.EventBus;
import dev.kapy.event.PacketReceiveEvent;
import dev.kapy.event.PacketSendEvent;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts cancellable PacketSendEvent / PacketReceiveEvent around the network. */
@Mixin(Connection.class)
public abstract class ConnectionMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
	private void kapy$onSend(Packet<?> packet, CallbackInfo ci) {
		PacketSendEvent event = new PacketSendEvent(packet);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}

	@Inject(method = "channelRead0", at = @At("HEAD"), cancellable = true)
	private void kapy$onReceive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
		PacketReceiveEvent event = new PacketReceiveEvent(packet);
		EventBus.post(event);
		if (event.isCancelled()) {
			ci.cancel();
		}
	}
}
