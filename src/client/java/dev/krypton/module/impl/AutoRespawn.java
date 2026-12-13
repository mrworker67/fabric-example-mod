package dev.krypton.module.impl;

import dev.krypton.event.Subscribe;
import dev.krypton.event.WorldTickEvent;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;
import dev.krypton.setting.NumberSetting;

import net.minecraft.client.Minecraft;

/** Auto Respawn - Automatically respawns you when you die (MISC). */
public class AutoRespawn extends Module {
	private final NumberSetting delay = new NumberSetting("Delay", 0, 0, 1000, 50);
	private long deathTime = -1;

	public AutoRespawn() {
		super("Auto Respawn", "Automatically respawns you when you die", ModuleCategory.MISC, 0L);
	}

	@Override
	public void init() {
		addSetting(delay);
	}

	@Subscribe
	public void onWorldTick(WorldTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) {
			return;
		}
		if (mc.player.isDeadOrDying()) {
			if (deathTime < 0) {
				deathTime = System.currentTimeMillis();
			} else if (System.currentTimeMillis() - deathTime >= delay.getValue()) {
				mc.player.respawn();
				deathTime = -1;
			}
		} else {
			deathTime = -1;
		}
	}

	@Override
	public void onDisable() {
		deathTime = -1;
	}
}
