package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.hud.HudRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingModule extends HudModule {
	private static final int GOOD = 0xFF7BFF8A;
	private static final int FAIR = 0xFFFFE066;
	private static final int POOR = 0xFFFF5C5C;
	private static final int UNKNOWN = 0xFF3A3A44;

	public PingModule() {
		super("ping", "Ping", "Shows your latency to the server in milliseconds.", 1.0, 11.0);
	}

	@Override
	public int contentWidth() {
		return 48;
	}

	@Override
	public int contentHeight() {
		return HudRenderer.LABEL_HEIGHT + HudRenderer.ROW_GAP + HudRenderer.LINE_HEIGHT;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		HudRenderer.label(graphics, "PING", x, y);

		int latency = latency();
		int row = y + HudRenderer.VALUE_ROW;
		HudRenderer.dot(graphics, x, row + 2, color(latency));

		String value = latency < 0 ? "--" : String.valueOf(latency);
		int width = HudRenderer.text(graphics, value, x + 9, row, KapyTheme.TEXT);
		HudRenderer.text(graphics, "ms", x + 9 + width + 2, row, KapyTheme.TEXT_DIM);
	}

	private static int latency() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() == null || minecraft.player == null) {
			return -1;
		}

		PlayerInfo info = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	private static int color(int latency) {
		if (latency < 0) {
			return UNKNOWN;
		}
		if (latency <= 80) {
			return GOOD;
		}
		return latency <= 150 ? FAIR : POOR;
	}
}
