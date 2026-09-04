package com.donutsmp.client.module;

import com.donutsmp.client.DonutsmpClient;
import com.donutsmp.client.config.ModConfig;
import com.donutsmp.client.freecam.FreecamController;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Freecam (Render category): a detached, client side camera.
 *
 * <p>While active the real player is frozen in place (invisible) and the
 * render camera flies around. WASD flies along the view direction
 * (creative-style), Space / Shift move straight up / down. Horizontal and
 * vertical speed are configurable from 1 to 5.</p>
 */
public class FreecamModule extends Module {
	private final ModConfig config;

	public FreecamModule(ModConfig config) {
		super("Freecam", Category.RENDER);
		this.config = config;
	}

	@Override
	public int getKeyCode() {
		return this.config.freecamKey;
	}

	@Override
	public void setKeyCode(int keyCode) {
		this.config.freecamKey = keyCode;
	}

	public double getHorizontalSpeed() {
		return this.config.freecamHorizontalSpeed;
	}

	public double getVerticalSpeed() {
		return this.config.freecamVerticalSpeed;
	}

	public void setHorizontalSpeed(double value) {
		this.config.freecamHorizontalSpeed = ModConfig.clampFreecamSpeed(value);
	}

	public void setVerticalSpeed(double value) {
		this.config.freecamVerticalSpeed = ModConfig.clampFreecamSpeed(value);
	}

	@Override
	protected boolean onEnable() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (mc.level == null || player == null || mc.gameMode == null || !player.isAlive()
			|| player.isPassenger() || player.isDeadOrDying() || mc.gameMode.isSpectator()) {
			if (player != null) {
				player.displayClientMessage(Component.literal("Freecam can't start right now.").withStyle(ChatFormatting.RED), false);
			}
			return false;
		}
		// Freecam and Fly control the same body - never both at once.
		FlyModule fly = DonutsmpClient.getFly();
		if (fly != null && fly.isEnabled()) {
			fly.setEnabled(false);
		}
		return FreecamController.INSTANCE.enable(this, mc);
	}

	@Override
	protected boolean onDisable() {
		FreecamController.INSTANCE.disable(Minecraft.getInstance());
		return true;
	}
}
