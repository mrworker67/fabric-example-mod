package dev.krypton.module.impl;

import dev.krypton.event.HudRenderEvent;
import dev.krypton.event.Subscribe;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.NumberSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Crosshair - Replaces the vanilla crosshair with a customizable one (RENDER). */
public class Crosshair extends Module {
	private final NumberSetting gap = new NumberSetting("Gap", 4, 0, 32, 1);
	private final NumberSetting length = new NumberSetting("Length", 8, 1, 64, 1);
	private final NumberSetting thickness = new NumberSetting("Thickness", 1, 1, 8, 1);
	private final ColorPaletteSetting color = new ColorPaletteSetting("Color", 0xFFFFFFFF);
	private final BooleanSetting outline = new BooleanSetting("Outline", false);
	private final BooleanSetting centerDot = new BooleanSetting("Center Dot", true);
	private final BooleanSetting tShaped = new BooleanSetting("T Shaped", false);
	private final BooleanSetting redOnTarget = new BooleanSetting("Red On Target", false);
	private final BooleanSetting showCooldown = new BooleanSetting("Show Cooldown", false);
	private final BooleanSetting showCharge = new BooleanSetting("Show Charge", false);

	public Crosshair() {
		super("Crosshair", "Replaces the vanilla crosshair with a customizable one", ModuleCategory.RENDER, 0L);
	}

	@Override
	public void init() {
		addSettings(gap, length, thickness, color, outline, centerDot, tShaped, redOnTarget, showCooldown, showCharge);
	}

	@Subscribe
	public void onHudRender(HudRenderEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.options.hideGui) {
			return;
		}
		GuiGraphics graphics = event.graphics;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		int cx = w / 2;
		int cy = h / 2;
		int g = gap.getInt();
		int len = length.getInt();
		int t = thickness.getInt();
		int argb = color.getValue();

		if (redOnTarget.isValue() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() != null) {
			argb = 0xFFFF0000;
		}

		// Outline pass (drawn 1px larger in black) then the cross itself.
		int outlineArgb = 0xFF000000;
		if (outline.isValue()) {
			drawCross(graphics, cx, cy, g, len + 1, t + 2, outlineArgb);
		}
		drawCross(graphics, cx, cy, g, len, t, argb);
		if (centerDot.isValue()) {
			graphics.fill(cx - t / 2, cy - t / 2, cx - t / 2 + t, cy - t / 2 + t, argb);
		}
		if (showCooldown.isValue() && mc.player.getAttackStrengthScale(event.tickDelta) < 1.0f) {
			float scale = mc.player.getAttackStrengthScale(event.tickDelta);
			graphics.fill(cx - len, cy + g + 4, cx - len + (int) (len * 2 * scale), cy + g + 5, argb);
		}
	}

	private void drawCross(GuiGraphics graphics, int cx, int cy, int gap, int len, int thickness, int argb) {
		int half = thickness / 2;
		graphics.fill(cx - gap - len - half, cy - half, cx - gap - half, cy - half + thickness, argb); // left
		graphics.fill(cx + gap + half, cy - half, cx + gap + len + half, cy - half + thickness, argb); // right
		graphics.fill(cx - half, cy - gap - len - half, cx - half + thickness, cy - gap - half, argb); // top
		if (!tShaped.isValue()) {
			graphics.fill(cx - half, cy + gap + half, cx - half + thickness, cy + gap + len + half, argb); // bottom
		}
	}

	/** Whether an entity is currently under the crosshair (used by redOnTarget). */
	private boolean hasTarget(Entity entity) {
		return entity != null;
	}
}
