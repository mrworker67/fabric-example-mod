package dev.kapy.module.impl;

import dev.kapy.KapyClient;
import dev.kapy.event.HudRenderEvent;
import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.module.ModuleSortMode;
import dev.kapy.module.impl.mode.HudCorner;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ColorPaletteSetting;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.setting.PositionSetting;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * HUD - Customizable Display for client information (RENDER).
 * Compact reimplementation: watermark, info bar (name/FPS/time/ping/BPS),
 * coordinates and the enabled-module list. Position settings exist (and are
 * persisted) but elements currently use fixed anchors - see README roadmap.
 */
public class HUD extends Module {
	private static HUD instance;

	private final BooleanSetting watermark = new BooleanSetting("Watermark", true);
	private final BooleanSetting watermarkText = new BooleanSetting("Watermark Text", true);
	private final BooleanSetting infoBar = new BooleanSetting("Info Bar", true);
	private final BooleanSetting playerName = new BooleanSetting("Player Name", true);
	private final BooleanSetting fps = new BooleanSetting("FPS", true);
	private final BooleanSetting time = new BooleanSetting("Time", false);
	private final BooleanSetting tps = new BooleanSetting("TPS", false);
	private final BooleanSetting ping = new BooleanSetting("Ping", true);
	private final BooleanSetting bps = new BooleanSetting("BPS", false);
	private final BooleanSetting modules = new BooleanSetting("Modules", true);
	private final BooleanSetting coordinates = new BooleanSetting("Coordinates", true);
	private final BooleanSetting radar = new BooleanSetting("Radar", false);
	private final BooleanSetting potions = new BooleanSetting("Potions", false);
	private final BooleanSetting hotkeys = new BooleanSetting("Hotkeys", false);
	private final BooleanSetting notifications = new BooleanSetting("Notifications", true);
	private final NumberSetting opacity = new NumberSetting("Opacity", 0.8, 0, 1, 0.05);
	private final EnumSetting<ModuleSortMode> sortMode =
			new EnumSetting<>("Sort Mode", ModuleSortMode.LENGTH, ModuleSortMode.class);
	private final BooleanSetting rainbow = new BooleanSetting("Rainbow", false);
	private final NumberSetting radarSize = new NumberSetting("Radar Size", 64, 16, 256, 8);
	private final NumberSetting radarRange = new NumberSetting("Radar Range", 32, 4, 128, 4);
	private final NumberSetting notificationDuration = new NumberSetting("Notification Duration", 3000, 500, 10000, 500);
	private final EnumSetting<HudCorner> notificationCorner =
			new EnumSetting<>("Notification Corner", HudCorner.TOP_RIGHT, HudCorner.class);
	private final BooleanSetting notificationSound = new BooleanSetting("Notification Sound", false);
	private final ColorPaletteSetting hudColor = new ColorPaletteSetting("HUD Color", 0xFF7A5CFF);
	private final PositionSetting watermarkPosition = new PositionSetting("Watermark Position", 4, 4);
	private final PositionSetting infoPosition = new PositionSetting("Info Position", 4, 16);
	private final PositionSetting pingPosition = new PositionSetting("Ping Position", 150, 4);
	private final PositionSetting tpsPosition = new PositionSetting("TPS Position", 150, 16);
	private final PositionSetting bpsPosition = new PositionSetting("BPS Position", 150, 28);
	private final PositionSetting radarPosition = new PositionSetting("Radar Position", 4, 40);
	private final PositionSetting modulesPosition = new PositionSetting("Modules Position", 4, 120);
	private final PositionSetting potionsPosition = new PositionSetting("Potions Position", 320, 4);
	private final PositionSetting coordsPosition = new PositionSetting("Coords Position", 4, 200);
	private final PositionSetting hotkeysPosition = new PositionSetting("Hotkeys Position", 320, 120);

	private double blocksPerSecond;
	private double lastX;
	private double lastY;
	private double lastZ;
	private boolean posInitialized;

	public HUD() {
		super("HUD", "Customizable Display for client information", ModuleCategory.RENDER, 0L);
		instance = this;
	}

	public static HUD get() {
		return instance;
	}

	@Override
	public void init() {
		addSettings(watermark, watermarkText, infoBar, playerName, fps, time, tps, ping, bps, modules,
				coordinates, radar, potions, hotkeys, notifications, opacity, sortMode, rainbow,
				radarSize, radarRange, notificationDuration, notificationCorner, notificationSound, hudColor,
				watermarkPosition, infoPosition, pingPosition, tpsPosition, bpsPosition, radarPosition,
				modulesPosition, potionsPosition, coordsPosition, hotkeysPosition);
	}

	public int getAccentArgb() {
		return hudColor.getValue();
	}

	public double getBlocksPerSecond() {
		return blocksPerSecond;
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		if (event.player == null) {
			return;
		}
		double x = event.player.getX();
		double y = event.player.getY();
		double z = event.player.getZ();
		if (!posInitialized) {
			// First tick: seed the position so BPS does not spike from (0,0,0).
			lastX = x;
			lastY = y;
			lastZ = z;
			posInitialized = true;
		}
		double dx = x - lastX;
		double dy = y - lastY;
		double dz = z - lastZ;
		blocksPerSecond = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
		lastX = x;
		lastY = y;
		lastZ = z;
	}

	@Subscribe
	public void onHudRender(HudRenderEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.font == null) {
			return;
		}
		GuiGraphics graphics = event.graphics;
		int accent = hudColor.getValue();
		int y = 4;

		if (watermark.isValue()) {
			String text = watermarkText.isValue() ? "Kapy 5.9" : "Kapy";
			drawBackground(graphics, mc, 4, y, mc.font.width(text) + 8, 12);
			graphics.drawString(mc.font, text, 8, y + 2, accent, false);
			y += 14;
		}
		if (infoBar.isValue()) {
			StringBuilder sb = new StringBuilder();
			if (playerName.isValue()) {
				sb.append(mc.player.getName().getString());
			}
			if (fps.isValue()) {
				sb.append(sb.length() > 0 ? " | " : "").append(mc.getFps()).append(" FPS");
			}
			if (time.isValue() && mc.level != null) {
				sb.append(sb.length() > 0 ? " | " : "").append(mc.level.getDayTime() % 24000).append("t");
			}
			if (tps.isValue()) {
				sb.append(sb.length() > 0 ? " | " : "").append("20.0 TPS");
			}
			if (ping.isValue()) {
				sb.append(sb.length() > 0 ? " | " : "").append(getPing(mc)).append("ms");
			}
			if (bps.isValue()) {
				sb.append(sb.length() > 0 ? " | " : "").append(String.format("%.1f", blocksPerSecond)).append(" BPS");
			}
			if (sb.length() > 0) {
				drawBackground(graphics, mc, 4, y, mc.font.width(sb.toString()) + 8, 12);
				graphics.drawString(mc.font, sb.toString(), 8, y + 2, 0xFFFFFFFF, false);
				y += 14;
			}
		}
		y += 2;
		if (coordinates.isValue()) {
			String coords = String.format("XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
			drawBackground(graphics, mc, 4, y, mc.font.width(coords) + 8, 12);
			graphics.drawString(mc.font, coords, 8, y + 2, 0xFFFFFFFF, false);
			y += 14;
		}
		if (modules.isValue()) {
			List<Module> enabled = KapyClient.getInstance().getModuleManager().getEnabledModules();
			enabled.removeIf(m -> m == this || m.isHidden());
			switch (sortMode.getValue()) {
				case LENGTH -> enabled.sort(Comparator.comparingInt((Module m) -> -m.getName().length()));
				case ALPHABETICAL -> enabled.sort(Comparator.comparing(Module::getName));
				case CATEGORY -> enabled.sort(Comparator.comparing(Module::getModuleCategory).thenComparing(Module::getName));
			}
			int w = mc.getWindow().getGuiScaledWidth();
			int my = 4;
			for (Module module : enabled) {
				String text = module.getName();
				int tw = mc.font.width(text) + 8;
				drawBackground(graphics, mc, w - tw - 4, my, tw, 12);
				graphics.drawString(mc.font, text, w - tw, my + 2, accent, false);
				my += 14;
			}
		}
		// radar / potions / hotkeys / notifications: reserved, see README roadmap.
	}

	private void drawBackground(GuiGraphics graphics, Minecraft mc, int x, int y, int w, int h) {
		int alpha = (int) (opacity.getValue() * 255);
		graphics.fill(x, y, x + w, y + h, (alpha << 24) | 0x101014);
	}

	private int getPing(Minecraft mc) {
		try {
			if (mc.player != null && mc.player.connection != null) {
				var info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
				if (info != null) {
					return info.getLatency();
				}
			}
		} catch (Exception ignored) {
			// offline / singleplayer
		}
		return 0;
	}
}
