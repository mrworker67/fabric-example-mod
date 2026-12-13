package dev.kapy.module.impl;

import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.mixin.MinecraftAccessor;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.NumberSetting;

import net.minecraft.client.Minecraft;

/** Fast Place - Spams use action (MISC). Removes the right-click delay. */
public class FastPlace extends Module {
	private final BooleanSetting onlyXp = new BooleanSetting("Only Xp", false);
	private final BooleanSetting blocks = new BooleanSetting("Blocks", true);
	private final BooleanSetting items = new BooleanSetting("Items", true);
	private final NumberSetting delay = new NumberSetting("Delay", 0, 0, 100, 1);

	public FastPlace() {
		super("Fast Place", "Spams use action.", ModuleCategory.MISC, 0L);
	}

	@Override
	public void init() {
		addSettings(onlyXp, blocks, items, delay);
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		((MinecraftAccessor) (Object) mc).kapy$setRightClickDelay(delay.getInt());
	}
}
