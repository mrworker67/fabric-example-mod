package com.kapy.client.mixin;

import com.kapy.client.module.Modules;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds the packets vanish plugins leak into the AntiVanish tracker.
 */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handlePlayerInfoUpdate", at = @At("TAIL"))
	private void kapy$playerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onPlayerInfoUpdate(packet);
	}

	@Inject(method = "handlePlayerInfoRemove", at = @At("TAIL"))
	private void kapy$playerInfoRemove(ClientboundPlayerInfoRemovePacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onPlayerInfoRemove(packet);
	}

	@Inject(method = "handleAddEntity", at = @At("TAIL"))
	private void kapy$addEntity(ClientboundAddEntityPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onAddEntity(packet);
	}

	@Inject(method = "handleRemoveEntities", at = @At("TAIL"))
	private void kapy$removeEntities(ClientboundRemoveEntitiesPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onRemoveEntities(packet);
	}

	@Inject(method = "handleSetEntityData", at = @At("TAIL"))
	private void kapy$setEntityData(ClientboundSetEntityDataPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onSetEntityData(packet);
	}

	@Inject(method = "handleSetEquipment", at = @At("TAIL"))
	private void kapy$setEquipment(ClientboundSetEquipmentPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onSetEquipment(packet);
	}

	@Inject(method = "handleAnimate", at = @At("TAIL"))
	private void kapy$animate(ClientboundAnimatePacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onAnimate(packet);
	}

	@Inject(method = "handleSoundEntityEvent", at = @At("TAIL"))
	private void kapy$soundEntity(ClientboundSoundEntityPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onSoundEntity(packet);
	}

	@Inject(method = "handleSetEntityPassengersPacket", at = @At("TAIL"))
	private void kapy$passengers(ClientboundSetPassengersPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onPassengers(packet);
	}

	@Inject(method = "handleBlockEvent", at = @At("TAIL"))
	private void kapy$blockEvent(ClientboundBlockEventPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onBlockEvent(packet);
	}

	@Inject(method = "handleBlockUpdate", at = @At("TAIL"))
	private void kapy$blockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onBlockUpdate(packet);
	}

	@Inject(method = "handleSetPlayerTeamPacket", at = @At("TAIL"))
	private void kapy$playerTeam(ClientboundSetPlayerTeamPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onPlayerTeam(packet);
	}

	@Inject(method = "handleWaypoint", at = @At("TAIL"))
	private void kapy$waypoint(ClientboundTrackedWaypointPacket packet, CallbackInfo callback) {
		Modules.ANTI_VANISH.onWaypoint(packet);
	}
}
