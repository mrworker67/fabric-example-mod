package dev.krypton.module.impl;

import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

import net.minecraft.client.Minecraft;

/** Fullbright - Lights up your world (RENDER). Raises gamma while enabled. */
public class Fullbright extends Module {
	private static Fullbright instance;
	private double previousGamma = 1.0;

	public Fullbright() {
		super("Fullbright", "Lights up your world", ModuleCategory.RENDER, 0L);
		instance = this;
	}

	public static Fullbright getFullbright() {
		return instance;
	}

	@Override
	public void onEnable() {
		if (client != null && client.options != null) {
			previousGamma = client.options.gamma().get();
			client.options.gamma().set(16.0);
		}
	}

	@Override
	public void onDisable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.options != null) {
			mc.options.gamma().set(previousGamma);
		}
	}
}
