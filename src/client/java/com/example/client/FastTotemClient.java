package com.example.client;

import net.fabricmc.api.ClientModInitializer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FastTotemClient implements ClientModInitializer {
	// Slot 45 in the player inventory menu is the offhand slot.
	private static final int OFFHAND_MENU_SLOT = 45;

	private static long lastEquipTime;

	@Override
	public void onInitializeClient() {
	}

	public static boolean tryEquip(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;

		if (player == null || minecraft.gameMode == null || player.isSpectator()) {
			return false;
		}

		if (!player.getOffhandItem().isEmpty()) {
			return false;
		}

		long now = Util.getMillis();

		if (now - lastEquipTime < 150 || !player.inventoryMenu.getCarried().isEmpty()) {
			return false;
		}

		ItemStack mainStack = player.getMainHandItem();

		if (mainStack.is(Items.TOTEM_OF_UNDYING)) {
			// Send the exact packet vanilla sends when pressing F, so the
			// swap is fully server-side and never a ghost item.
			player.connection.send(new ServerboundPlayerActionPacket(
					ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
					BlockPos.ZERO, Direction.DOWN));
			player.swing(InteractionHand.MAIN_HAND);
			lastEquipTime = now;

			return true;
		}

		Inventory inventory = player.getInventory();

		for (int i = 0; i < inventory.getNonEquipmentItems().size(); i++) {
			if (!inventory.getNonEquipmentItems().get(i).is(Items.TOTEM_OF_UNDYING)) {
				continue;
			}

			// Hotbar slots 0-8 live at menu slots 36-44; main inventory maps directly.
			int menuSlot = i < 9 ? 36 + i : i;

			minecraft.gameMode.handleContainerInput(player.inventoryMenu.containerId, menuSlot, 0, ContainerInput.PICKUP, player);
			minecraft.gameMode.handleContainerInput(player.inventoryMenu.containerId, OFFHAND_MENU_SLOT, 0, ContainerInput.PICKUP, player);
			player.swing(InteractionHand.MAIN_HAND);
			lastEquipTime = now;

			return true;
		}

		return false;
	}
}
