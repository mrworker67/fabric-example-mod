package dev.kapy.mixin;

import dev.kapy.event.AttackEvent;
import dev.kapy.event.EventBus;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts AttackEvent when the player attacks an entity. */
@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void kapy$onAttack(Player player, Entity entity, CallbackInfo ci) {
		EventBus.post(new AttackEvent(entity));
	}
}
