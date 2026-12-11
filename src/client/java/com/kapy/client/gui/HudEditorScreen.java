package com.kapy.client.gui;

import com.kapy.client.hud.HudRenderer;
import com.kapy.client.module.ModuleManager;
import com.kapy.client.module.modules.HudModule;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Full-screen HUD layout editor.
 *
 * <p>This keeps the original percentage-based drag and wheel-resize model, but
 * frames the canvas in the same dark surfaces, blue accents and rounded chrome
 * as the ClickGUI.</p>
 */
public class HudEditorScreen extends Screen {
	private HudModule dragging;
	private double grabX;
	private double grabY;
	private long openedAtNanos = System.nanoTime();

	public HudEditorScreen() {
		super(Component.literal("Kapy HUD Editor"));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Kapy paints its own canvas in render().
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		float open = Math.min(1.0F, (System.nanoTime() - this.openedAtNanos) / 180_000_000.0F);
		float eased = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open);

		graphics.fillGradient(0, 0, this.width, this.height,
				KapyTheme.withAlpha(0x07080C, Math.round(180.0F * eased)),
				KapyTheme.withAlpha(0x11131A, Math.round(215.0F * eased)));

		// Blue-tinted alignment grid, kept deliberately faint.
		int grid = KapyTheme.withAlpha(KapyTheme.ACCENT, 12);
		for (int x = 0; x < this.width; x += 40) {
			graphics.fill(x, 0, x + 1, this.height, grid);
		}
		for (int y = 0; y < this.height; y += 40) {
			graphics.fill(0, y, this.width, y + 1, grid);
		}

		List<HudModule> modules = HudRenderer.visibleModules();

		if (modules.isEmpty()) {
			int panelWidth = Math.max(1, Math.min(330, this.width - 40));
			int panelHeight = 82;
			int panelX = (this.width - panelWidth) / 2;
			int panelY = (this.height - panelHeight) / 2;
			KapyTheme.panel(graphics, panelX, panelY, panelWidth, panelHeight, 8,
					KapyTheme.PANEL, KapyTheme.PANEL_BORDER);
			KapyTheme.diamond(graphics, this.width / 2, panelY + 22, 12, KapyTheme.ACCENT);
			graphics.drawCenteredString(this.font,
					KapyTheme.fit(this.font, "NO HUD ELEMENTS VISIBLE", Math.max(1, panelWidth - 16)),
					this.width / 2, panelY + 38, KapyTheme.TEXT);
			graphics.drawCenteredString(this.font,
					KapyTheme.fit(this.font, "Enable a HUD module in the HUD category first.",
							Math.max(1, panelWidth - 16)),
					this.width / 2, panelY + 52, KapyTheme.TEXT_MUTED);
		} else {
			for (HudModule module : modules) {
				HudRenderer.Layout layout = HudRenderer.draw(graphics, module, this.width, this.height);
				boolean active = module == this.dragging;
				boolean hovered = layout.contains(mouseX, mouseY);
				if (active || hovered) {
					this.renderSelection(graphics, layout, active);
				}
			}
		}

		// Chrome is painted after the cards so it stays legible even when a HUD
		// card is parked at the very top or bottom of the screen.
		this.renderTopBar(graphics, modules.size(), mouseX, mouseY);
		this.renderFooter(graphics, modules.size());
	}

	private void renderTopBar(GuiGraphics graphics, int moduleCount, int mouseX, int mouseY) {
		int width = Math.max(1, Math.min(470, this.width - 28));
		int x = (this.width - width) / 2;
		int y = 12;
		KapyTheme.panel(graphics, x, y, width, 43, 8, KapyTheme.PANEL, KapyTheme.PANEL_BORDER);
		graphics.fillGradient(x + 1, y + 1, x + width - 1, y + 8, 0x305B8CFF, 0x00000000);

		String count = moduleCount + (moduleCount == 1 ? " ELEMENT" : " ELEMENTS");
		int countWidth = this.font.width(count);
		int countX = x + width - countWidth - 14;
		boolean showCount = countWidth + 16 < width;
		int titleWidth = Math.max(1, countX - x - 24);
		graphics.drawString(this.font, KapyTheme.fit(this.font, "HUD EDITOR", titleWidth),
				x + 14, y + 11, KapyTheme.TEXT, false);
		String subtitle = "Drag to move  /  Scroll to resize  /  Esc to save";
		int subtitleWidth = Math.max(1, width - 28 - (showCount ? countWidth + 16 : 0));
		graphics.drawString(this.font, KapyTheme.fit(this.font, subtitle, subtitleWidth),
				x + 14, y + 25, KapyTheme.TEXT_MUTED, false);

		if (showCount) {
			KapyTheme.roundedRect(graphics, countX - 8, y + 13, countWidth + 16, 17, 4, KapyTheme.ACCENT_SOFT);
			graphics.drawString(this.font, count, countX, y + 18, KapyTheme.ACCENT_HOVER, false);
		}
	}

	private void renderSelection(GuiGraphics graphics, HudRenderer.Layout layout, boolean active) {
		int color = active ? KapyTheme.ACCENT : KapyTheme.ACCENT_DARK;
		graphics.fill(layout.x() - 1, layout.y() - 1, layout.x() + layout.width() + 1,
				layout.y() + layout.height() + 1, KapyTheme.withAlpha(KapyTheme.ACCENT, active ? 30 : 16));
		graphics.renderOutline(layout.x() - 1, layout.y() - 1, layout.width() + 2, layout.height() + 2, color);

		if (active) {
			int handle = 4;
			graphics.fill(layout.x() - 1, layout.y() - 1, layout.x() + handle, layout.y() + handle, KapyTheme.TEXT);
			graphics.fill(layout.x() + layout.width() - handle, layout.y() - 1,
					layout.x() + layout.width(), layout.y() + handle, KapyTheme.TEXT);
			graphics.fill(layout.x() - 1, layout.y() + layout.height() - handle,
					layout.x() + handle, layout.y() + layout.height(), KapyTheme.TEXT);
			graphics.fill(layout.x() + layout.width() - handle, layout.y() + layout.height() - handle,
					layout.x() + layout.width(), layout.y() + layout.height(), KapyTheme.TEXT);
		}

		String size = layout.width() + " x " + layout.height();
		int textWidth = this.font.width(size);
		int labelX = Math.max(2, Math.min(this.width - textWidth - 14, layout.x()));
		int labelY = layout.y() - 17;
		if (labelY < 4) {
			labelY = layout.y() + layout.height() + 4;
		}
		KapyTheme.roundedRect(graphics, labelX, labelY, textWidth + 10, 14, 4,
				active ? KapyTheme.ACCENT : KapyTheme.withAlpha(0xFF111218, 220));
		graphics.drawString(this.font, size, labelX + 5, labelY + 3,
				active ? 0xFFFFFFFF : KapyTheme.TEXT_MUTED, false);
	}

	private void renderFooter(GuiGraphics graphics, int moduleCount) {
		String hint = moduleCount == 0
				? "Esc to save and close"
				: "Drag cards to move  /  Scroll over a card to resize  /  Esc to save and close";
		int width = Math.max(1, Math.min(this.width - 28, this.font.width(hint) + 26));
		int x = (this.width - width) / 2;
		int y = Math.max(4, this.height - 30);
		KapyTheme.roundedRect(graphics, x, y, width, 19, 5, KapyTheme.withAlpha(KapyTheme.SIDEBAR, 0xD9));
		graphics.renderOutline(x, y, width, 19, KapyTheme.PANEL_BORDER);
		graphics.drawString(this.font, KapyTheme.fit(this.font, hint, width - 12), x + 6, y + 6,
				KapyTheme.TEXT_MUTED, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (click.button() != 0) {
			return super.mouseClicked(click, doubled);
		}

		List<HudModule> modules = HudRenderer.visibleModules();
		for (int i = modules.size() - 1; i >= 0; i--) {
			HudModule module = modules.get(i);
			HudRenderer.Layout layout = HudRenderer.layout(module, this.width, this.height);
			if (!layout.contains(click.x(), click.y())) {
				continue;
			}

			this.dragging = module;
			this.grabX = click.x() - layout.x();
			this.grabY = click.y() - layout.y();
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double dragX, double dragY) {
		if (this.dragging == null || click.button() != 0) {
			return super.mouseDragged(click, dragX, dragY);
		}

		HudModule module = this.dragging;
		HudRenderer.Layout layout = HudRenderer.layout(module, this.width, this.height);
		int freeX = Math.max(0, this.width - layout.width());
		int freeY = Math.max(0, this.height - layout.height());

		double targetX = click.x() - this.grabX;
		double targetY = click.y() - this.grabY;
		module.x.set(freeX == 0 ? 0.0 : targetX / freeX * 100.0);
		module.y.set(freeY == 0 ? 0.0 : targetY / freeY * 100.0);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (click.button() == 0 && this.dragging != null) {
			this.dragging = null;
			ModuleManager.save();
			return true;
		}
		return super.mouseReleased(click);
	}

	/**
	 * Scroll over a card to resize it. Scale is the module's real scale setting;
	 * this is only a shortcut to the same value exposed in the settings panel.
	 */
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (verticalAmount != 0.0) {
			List<HudModule> modules = HudRenderer.visibleModules();
			for (int i = modules.size() - 1; i >= 0; i--) {
				HudModule module = modules.get(i);
				HudRenderer.Layout layout = HudRenderer.layout(module, this.width, this.height);
				if (!layout.contains(mouseX, mouseY)) {
					continue;
				}

				module.scale.set(module.scale.value() + verticalAmount * 0.05);
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		ModuleManager.save();
		this.minecraft.setScreen(new KapyScreen());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
