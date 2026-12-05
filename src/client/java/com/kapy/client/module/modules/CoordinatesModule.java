package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.hud.HudRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Locale;

/**
 * Shows the position in the current dimension plus its counterpart, converted
 * with the 1:8 nether ratio.
 */
public class CoordinatesModule extends HudModule {
	private static final int TAG_WIDTH = 22;
	private static final int MIN_WIDTH = 62;

	public CoordinatesModule() {
		super("coordinates", "Coordinates", "Shows your overworld and nether coordinates.", 1.0, 16.0);
	}

	private record Row(String tag, String numbers) {
	}

	private record Rows(Row first, Row second) {
	}

	private static Rows rows() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.level == null) {
			return new Rows(new Row("OW", "-"), new Row("NE", "-"));
		}

		BlockPos pos = minecraft.player.blockPosition();
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();

		if (minecraft.level.dimension() == Level.NETHER) {
			return new Rows(new Row("NE", numbers(x, y, z)), new Row("OW", numbers(x * 8, y, z * 8)));
		}
		if (minecraft.level.dimension() == Level.END) {
			return new Rows(new Row("END", numbers(x, y, z)), null);
		}
		return new Rows(new Row("OW", numbers(x, y, z)), new Row("NE", numbers(scale(x), y, scale(z))));
	}

	private static int scale(int coordinate) {
		return (int) Math.floor(coordinate / 8.0);
	}

	private static String numbers(int x, int y, int z) {
		return String.format(Locale.ROOT, "%d %d %d", x, y, z);
	}

	@Override
	public int contentWidth() {
		Font font = Minecraft.getInstance().font;
		Rows rows = rows();
		int width = Math.max(MIN_WIDTH, TAG_WIDTH + font.width(rows.first().numbers()));
		if (rows.second() != null) {
			width = Math.max(width, TAG_WIDTH + font.width(rows.second().numbers()));
		}
		return width;
	}

	@Override
	public int contentHeight() {
		return HudRenderer.LABEL_HEIGHT + HudRenderer.ROW_GAP + HudRenderer.LINE_HEIGHT * 2;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		HudRenderer.label(graphics, "POSITION", x, y);

		int rowY = y + HudRenderer.VALUE_ROW;
		Rows rows = rows();
		drawRow(graphics, x, rowY, rows.first());
		if (rows.second() != null) {
			drawRow(graphics, x, rowY + HudRenderer.LINE_HEIGHT, rows.second());
		}
	}

	private static void drawRow(GuiGraphics graphics, int x, int y, Row row) {
		HudRenderer.text(graphics, row.tag(), x, y, KapyTheme.TEXT_DIM);
		HudRenderer.text(graphics, row.numbers(), x + TAG_WIDTH, y, KapyTheme.TEXT);
	}
}
