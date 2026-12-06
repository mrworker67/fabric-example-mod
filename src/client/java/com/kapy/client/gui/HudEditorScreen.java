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
 * Lets every enabled HUD module be dragged around the screen. Positions are
 * stored as percentages, so a layout survives a window size change.
 */
public class HudEditorScreen extends Screen {
	private HudModule dragging;
	private double grabX;
	private double grabY;

	public HudEditorScreen() {
		super(Component.literal("Kapy HUD Editor"));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Kapy paints its own backdrop in render().
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fillGradient(0, 0, this.width, this.height, 0xC6000000, 0xD4020204);

		// A faint grid makes the drag targets easier to line up by eye.
		int grid = 0x0CFFFFFF;
		for (int x = 0; x < this.width; x += 40) {
			graphics.fill(x, 0, x + 1, this.height, grid);
		}
		for (int y = 0; y < this.height; y += 40) {
			graphics.fill(0, y, this.width, y + 1, grid);
		}

		String title = "HUD EDITOR";
		KapyTheme.trackedCentered(graphics, this.font, title, this.width / 2, 18, KapyTheme.TEXT, 2);
		graphics.drawCenteredString(this.font, "Drag to move  -  Scroll to resize  -  Esc to save and close",
				this.width / 2, 34, KapyTheme.TEXT_DIM);

		List<HudModule> modules = HudRenderer.visibleModules();
		if (modules.isEmpty()) {
			graphics.drawCenteredString(this.font, "Enable a HUD module in the HUD category first.",
					this.width / 2, this.height / 2, KapyTheme.TEXT_MUTED);
			return;
		}

		for (HudModule module : modules) {
			HudRenderer.Layout layout = HudRenderer.draw(graphics, module, this.width, this.height);
			boolean active = module == this.dragging;
			boolean hovered = layout.contains(mouseX, mouseY);
			if (active || hovered) {
				graphics.renderOutline(layout.x() - 1, layout.y() - 1, layout.width() + 2, layout.height() + 2,
						active ? KapyTheme.TEXT : KapyTheme.TEXT_DIM);
			}
		}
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
	 * Scroll over a card to resize it. Scale is the same setting the module's
	 * settings page exposes, just reachable without leaving the editor.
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
				// Saved once on close; writing the config on every wheel tick made
				// resizing a card stutter.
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
