package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyTheme;
import com.kapy.client.hud.HudRenderer;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayDeque;
import java.util.Deque;

public class CpsModule extends HudModule {
	private static final Object LOCK = new Object();
	private static final Deque<Long> LEFT = new ArrayDeque<>();
	private static final Deque<Long> RIGHT = new ArrayDeque<>();
	private static final int MAX_SAMPLES = 64;

	public CpsModule() {
		super("cps", "CPS", "Shows left and right clicks per second.", 1.0, 6.0);
	}

	/**
	 * Called from the mouse handler for every real in-game button press.
	 */
	public static void recordClick(int button) {
		Deque<Long> queue = button == 0 ? LEFT : button == 1 ? RIGHT : null;
		if (queue == null) {
			return;
		}

		synchronized (LOCK) {
			queue.addLast(System.currentTimeMillis());
			while (queue.size() > MAX_SAMPLES) {
				queue.removeFirst();
			}
		}
	}

	private static int count(Deque<Long> queue) {
		long cutoff = System.currentTimeMillis() - 1_000L;
		synchronized (LOCK) {
			while (!queue.isEmpty() && queue.peekFirst() < cutoff) {
				queue.removeFirst();
			}
			return queue.size();
		}
	}

	@Override
	public int contentWidth() {
		return 64;
	}

	@Override
	public int contentHeight() {
		return HudRenderer.LABEL_HEIGHT + HudRenderer.ROW_GAP + HudRenderer.LINE_HEIGHT;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		HudRenderer.label(graphics, "CPS", x, y);
		int row = y + HudRenderer.VALUE_ROW;

		int leftWidth = HudRenderer.text(graphics, "L", x, row, KapyTheme.TEXT_DIM);
		HudRenderer.text(graphics, String.valueOf(count(LEFT)), x + leftWidth + 3, row, KapyTheme.TEXT);

		int rightX = x + 36;
		int rightWidth = HudRenderer.text(graphics, "R", rightX, row, KapyTheme.TEXT_DIM);
		HudRenderer.text(graphics, String.valueOf(count(RIGHT)), rightX + rightWidth + 3, row, KapyTheme.TEXT);
	}
}
