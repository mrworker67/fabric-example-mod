package dev.kapy.module.impl;

import dev.kapy.event.AttackEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.setting.BlockListSetting;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ItemSetting;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * No Hit Delay - Doesn't let you miss your sword/axe hits (COMBAT).
 * Clears Minecraft's missTime after an attack, like the original.
 */
public class NoHitDelay extends Module {
	private final BooleanSetting onlyItem = new BooleanSetting("Only Item", false);
	private final ItemSetting item = new ItemSetting("Item", "");
	private final BooleanSetting air = new BooleanSetting("Air", true);
	private final BooleanSetting blocks = new BooleanSetting("Blocks", true);
	private final BlockListSetting whitelistBlocks = new BlockListSetting("Whitelist Blocks", List.of());

	public NoHitDelay() {
		super("No Hit Delay", "Doesn't let you miss your sword/axe hits", ModuleCategory.COMBAT, 0L);
	}

	@Override
	public void init() {
		addSettings(onlyItem, item, air, blocks, whitelistBlocks);
		air.setVisibility(() -> true);
		item.setVisibility(onlyItem::isValue);
	}

	@Subscribe
	public void onAttack(AttackEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) {
			return;
		}
		if (onlyItem.isValue()) {
			ItemStack held = mc.player.getMainHandItem();
			String heldId = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
			if (!heldId.equals(item.getValue())) {
				return;
			}
		}
		((dev.kapy.mixin.MinecraftAccessor) (Object) mc).kapy$setMissTime(0);
	}
}
