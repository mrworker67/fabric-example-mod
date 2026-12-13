package dev.krypton.mixin;

import dev.krypton.event.AttackEvent;
import dev.krypton.event.EventBus;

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
	private void krypton$onAttack(Player player, Entity entity, CallbackInfo ci) {
		EventBus.post(new AttackEvent(entity));
	}
}
