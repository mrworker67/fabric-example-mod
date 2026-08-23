package com.example;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FastTotem implements ModInitializer {
	public static final String MOD_ID = "fasttotem";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		UseItemCallback.EVENT.register((player, world, hand) -> equipTotem(player, hand, true));
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> equipTotem(player, hand, false));
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> equipTotem(player, hand, false));

		LOGGER.info("Fast Totem initialized");
	}

	private static InteractionResult equipTotem(Player player, InteractionHand hand, boolean searchInventory) {
		if (hand != InteractionHand.MAIN_HAND || !player.getOffhandItem().isEmpty()) {
			return InteractionResult.PASS;
		}

		ItemStack mainStack = player.getMainHandItem();

		// A totem held in the main hand moves straight to the offhand,
		// wherever the player aimed the click.
		if (mainStack.is(Items.TOTEM_OF_UNDYING)) {
			player.setItemInHand(InteractionHand.OFF_HAND, mainStack.copy());
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

			return InteractionResult.SUCCESS;
		}

		// Otherwise, only reach into the inventory when the main hand is
		// empty and the click was not aimed at a block or entity, so normal
		// interactions stay untouched.
		if (!searchInventory || !mainStack.isEmpty()) {
			return InteractionResult.PASS;
		}

		Inventory inventory = player.getInventory();

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
				player.setItemInHand(InteractionHand.OFF_HAND, inventory.removeItem(i, 1));

				return InteractionResult.SUCCESS;
			}
		}

		return InteractionResult.PASS;
	}
}
