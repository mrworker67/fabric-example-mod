package dev.kapy.module.impl;

import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.module.impl.mode.InventoryTotemTriggerMode;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.NumberSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Auto Totem - Automatically holds totem in your off hand (COMBAT).
 * Original dataValue=36 (preferred inventory slot range start of the hotbar era).
 * Basic version: swaps a totem into the offhand slot (InventoryMenu slot 45,
 * vanilla swap button 40) whenever the offhand is not already a totem.
 */
public class AutoTotem extends Module {
	private final EnumSetting<InventoryTotemTriggerMode> mode =
			new EnumSetting<>("Mode", InventoryTotemTriggerMode.values()[0], InventoryTotemTriggerMode.class);
	private final NumberSetting delay = new NumberSetting("Delay", 1, 0, 20, 1);

	private int cooldown;

	public AutoTotem() {
		super("Auto Totem", "Automatically holds totem in your off hand", ModuleCategory.COMBAT, 36L);
	}

	@Override
	public void init() {
		addSettings(mode, delay);
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.gameMode == null) {
			return;
		}
		if (cooldown-- > 0) {
			return;
		}
		// Only click when the plain player inventory is the open container.
		// With a chest/other container open, containerId would not match the
		// server's active container and swap-clicks could desync/lose items.
		if (mc.player.containerMenu != mc.player.inventoryMenu) {
			return;
		}
		if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
			return;
		}
		// Only main inventory + hotbar (0-35). Armor/offhand slots have a
		// different container mapping and must never be swap-clicked.
		for (int i = 0; i < 36 && i < mc.player.getInventory().getContainerSize(); i++) {
			ItemStack stack = mc.player.getInventory().getItem(i);
			if (stack.is(Items.TOTEM_OF_UNDYING)) {
				// InventoryMenu: hotbar 0-8 -> container 36-44, main 9-35 -> container 9-35.
				int containerSlot = i < 9 ? 36 + i : i;
				mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, containerSlot, 40, ClickType.SWAP, mc.player);
				cooldown = delay.getInt();
				return;
			}
		}
	}
}
